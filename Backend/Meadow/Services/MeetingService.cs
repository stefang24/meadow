using Meadow.Common.Helpers.JsonHelper;
using Meadow.Context;
using Meadow.Hubs;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using System;

namespace Meadow.Services;

public class MeetingService
{
    private readonly MeadowDbContext _context;
    private readonly FirebaseService _firebaseService;
    private readonly ILogger<MeetingService> _logger;
    private readonly IHubContext<ChatHub> _hubContext;

    public MeetingService(
        MeadowDbContext context,
        FirebaseService firebaseService,
        ILogger<MeetingService> logger,
        IHubContext<ChatHub> hubContext)
    {
        _context = context;
        _firebaseService = firebaseService;
        _logger = logger;
        _hubContext = hubContext;
    }

    /// <summary>
    /// Get matched users for a meeting based on interests, gender, and exclusions
    /// ✅ UPDATED: Excludes kicked users from being shown as potential invites
    /// </summary>
    public async Task<List<MatchedUserDto>> GetMatchedUsersForMeeting(
        long currentUserId,
        List<long> interestIds,
        int? preferredGender,
        long? facultyStudyProgramId)
    {
        // ✅ FIXED: Add parameter validation
        if (interestIds == null || !interestIds.Any())
        {
            _logger.LogWarning("GetMatchedUsersForMeeting called with empty interest IDs for user {UserId}", currentUserId);
            return new List<MatchedUserDto>();
        }

        try
        {
            // Get users who have blocked or been blocked by current user
            var blockedUserIds = await _context.UserBlocks
                .Where(b => b.BlockerId == currentUserId || b.BlockedId == currentUserId)
                .Select(b => b.BlockerId == currentUserId ? b.BlockedId : b.BlockerId)
                .ToListAsync();

            // Get banned users
            var bannedUserIds = await _context.Users
                .Where(u => u.IsBanned)
                .Select(u => u.Id)
                .ToListAsync();

            // ✅ NEW: Get users who were kicked from meetings by current user
            var kickedByCurrentUser = await _context.MeetingInvitations
                .Where(i => i.Meeting.CreatorUserId == currentUserId && i.Status == "Kicked")
                .Select(i => i.InvitedUserId)
                .Distinct()
                .ToListAsync();

            // ✅ UPDATED: Combine all excluded user IDs (including kicked users)
            var excludedUserIds = blockedUserIds
                .Concat(bannedUserIds)
                .Concat(kickedByCurrentUser)
                .Append(currentUserId)
                .Distinct()
                .ToList();

            // Build query for matched users
            var query = _context.Users
                .Where(u => !excludedUserIds.Contains(u.Id))
                .Where(u => u.UserInterests.Any(ui => interestIds.Contains(ui.InterestId)));

            // Filter by gender if specified
            if (preferredGender.HasValue && preferredGender.Value != 0)
            {
                var genderString = preferredGender.Value == 1 ? "Muški" : "Ženski";
                query = query.Where(u => u.Gender == genderString);
            }

            // Filter by faculty/study program if specified
            if (facultyStudyProgramId.HasValue)
            {
                query = query.Where(u => u.FacultyStudyProgramId == facultyStudyProgramId.Value);
            }

            var matchedUsers = await query
                .Include(u => u.UserInterests)
                    .ThenInclude(ui => ui.Interest)
                .Select(u => new
                {
                    User = u,
                    CommonInterests = u.UserInterests
                        .Where(ui => interestIds.Contains(ui.InterestId))
                        .Select(ui => ui.Interest)
                        .ToList()
                })
                .ToListAsync();

            // Order by number of common interests
            var result = matchedUsers
                .OrderByDescending(m => m.CommonInterests.Count)
                .Select(m => new MatchedUserDto
                {
                    UserId = m.User.Id,
                    FirstName = m.User.FirstName,
                    LastName = m.User.LastName,
                    Picture = m.User.Picture,
                    City = m.User.City,
                    Gender = m.User.Gender,
                    CommonInterests = m.CommonInterests.Select(i => new InterestDto
                    {
                        Id = i.Id,
                        Name = i.Name,
                        Category = i.Category,
                        IconUrl = i.IconUrl
                    }).ToList(),
                    CommonInterestCount = m.CommonInterests.Count,
                    IsAlreadyInvited = false
                })
                .ToList();

            _logger.LogInformation("Found {Count} matched users for user {UserId} (excluded {ExcludedCount} users including {KickedCount} kicked)",
                                  result.Count, currentUserId, excludedUserIds.Count, kickedByCurrentUser.Count);
            return result;
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging and re-throw
            _logger.LogError(ex, "Error getting matched users for meeting. UserId: {UserId}, InterestIds: {InterestIds}, PreferredGender: {Gender}, FacultyId: {FacultyId}",
                            currentUserId, string.Join(",", interestIds), preferredGender, facultyStudyProgramId);
            throw;
        }
    }

    /// <summary>
    /// Create a chat for the meeting
    /// </summary>
    public async Task<long?> CreateMeetingChat(Meeting meeting, List<long> participantUserIds)
    {
        try
        {
            // ✅ FIXED: Validate inputs
            if (meeting == null)
            {
                _logger.LogError("CreateMeetingChat called with null meeting");
                return null;
            }

            if (participantUserIds == null || !participantUserIds.Any())
            {
                _logger.LogWarning("CreateMeetingChat called with empty participant list for meeting {MeetingId}", meeting.Id);
                return null;
            }

            var chat = new Chat
            {
                ChatType = meeting.MeetingFormat == 0 ? "Private" : "Group",
                ChatName = meeting.MeetingFormat == 1 ? meeting.Title : null,
                ChatImageUrl = meeting.MeetingFormat == 1 ? "/images/group.jpg" : null,
                CreatedBy = meeting.CreatorUserId,
                CreatedAt = DateTime.UtcNow,
                LastMessageAt = DateTime.UtcNow,
                IsActive = true
            };

            _context.Chats.Add(chat);
            await _context.SaveChangesAsync();

            // Add participants
            foreach (var userId in participantUserIds)
            {
                _context.ChatParticipants.Add(new ChatParticipant
                {
                    ChatId = chat.ChatId,
                    UserId = userId,
                    JoinedAt = DateTime.UtcNow,
                    IsAdmin = userId == meeting.CreatorUserId
                });

                await _hubContext.Clients.User(userId.ToString())
                    .SendAsync("PrivateChatCreated", JsonHelper.Serialize(new
                    {
                        chatId = chat.ChatId,
                        chatType = "Private",
                        createdBy = userId,
                        createdByName = "",
                        createdByImage = "",
                        createdAt = chat.CreatedAt
                    }));

                var userConnections = ChatHub.GetConnections(userId);
                foreach (var connectionId in userConnections)
                {
                    await _hubContext.Groups.AddToGroupAsync(connectionId, $"Chat_{chat.ChatId}");
                }
            }

            await _context.SaveChangesAsync();



            _logger.LogInformation("Created chat {ChatId} for meeting {MeetingId} with {ParticipantCount} participants",
                                  chat.ChatId, meeting.Id, participantUserIds.Count);
            return chat.ChatId;
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging
            _logger.LogError(ex, "Error creating meeting chat for meeting {MeetingId}, format {Format}, creator {CreatorId}",
                            meeting?.Id, meeting?.MeetingFormat, meeting?.CreatorUserId);
            return null;
        }
    }

    /// <summary>
    /// Send invitation notifications
    /// </summary>
    public async Task SendInvitationNotifications(Meeting meeting, List<long> invitedUserIds, string creatorName)
    {
        try
        {
            // ✅ FIXED: Validate inputs
            if (meeting == null || invitedUserIds == null || !invitedUserIds.Any())
            {
                _logger.LogWarning("SendInvitationNotifications called with invalid parameters");
                return;
            }

            var notificationTitle = "Pozivnica za Sastanak";
            var notificationBody = $"{creatorName} te je pozvao/la na sastanak \"{meeting.Title}\"";
            var notificationData = new Dictionary<string, string>
            {
                { "type", "meeting_invitation" },
                { "meetingId", meeting.Id.ToString() },
                { "meetingTitle", meeting.Title }
            };

            await _firebaseService.SendNotificationToMultipleUsers(
                invitedUserIds,
                notificationTitle,
                notificationBody,
                notificationData
            );

            _logger.LogInformation("Sent invitation notifications for meeting {MeetingId} to {UserCount} users",
                                  meeting.Id, invitedUserIds.Count);
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging
            _logger.LogError(ex, "Error sending invitation notifications for meeting {MeetingId} to users: {UserIds}",
                            meeting?.Id, invitedUserIds != null ? string.Join(",", invitedUserIds) : "null");
        }
    }

    /// <summary>
    /// Add user to meeting chat
    /// </summary>
    public async Task<bool> AddUserToMeetingChat(long chatId, long userId)
    {
        try
        {
            var existingParticipant = await _context.ChatParticipants
                .FirstOrDefaultAsync(cp => cp.ChatId == chatId && cp.UserId == userId);

            if (existingParticipant != null)
            {
                // Reactivate if left previously
                if (existingParticipant.LeftAt != null)
                {
                    existingParticipant.LeftAt = null;
                    existingParticipant.JoinedAt = DateTime.UtcNow;
                    await _context.SaveChangesAsync();
                    _logger.LogInformation("Reactivated user {UserId} in chat {ChatId}", userId, chatId);

                    var userConnections2 = ChatHub.GetConnections(userId);
                    foreach (var connectionId in userConnections2)
                    {
                        await _hubContext.Groups.AddToGroupAsync(connectionId, $"Chat_{chatId}");
                    }
                }
                return true;
            }

            _context.ChatParticipants.Add(new ChatParticipant
            {
                ChatId = chatId,
                UserId = userId,
                JoinedAt = DateTime.UtcNow,
                IsAdmin = false
            });

            await _context.SaveChangesAsync();

            var chat = await _context.Chats.FindAsync(chatId);
            
            
            _logger.LogInformation("Added user {UserId} to chat {ChatId}", userId, chatId);

            var userConnections = ChatHub.GetConnections(userId);
            foreach (var connectionId in userConnections)
            {
                await _hubContext.Groups.AddToGroupAsync(connectionId, $"Chat_{chatId}");
            }

            if (chat != null)
            {
                await _hubContext.Clients.User(userId.ToString())
                        .SendAsync("GroupCreated", JsonHelper.Serialize(new
                        {
                            chatId = chat.ChatId,
                            chatName = chat.ChatName,
                            chatImageUrl = chat.ChatImageUrl,
                            createdBy = userId,
                            createdAt = chat.CreatedAt
                        }));
            }

            return true;
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging
            _logger.LogError(ex, "Error adding user {UserId} to meeting chat {ChatId}", userId, chatId);
            return false;
        }
    }

    /// <summary>
    /// Remove user from meeting chat
    /// </summary>
    public async Task<bool> RemoveUserFromMeetingChat(long chatId, long userId)
    {
        try
        {
            var participant = await _context.ChatParticipants
                .FirstOrDefaultAsync(cp => cp.ChatId == chatId && cp.UserId == userId);

            if (participant != null)
            {
                participant.LeftAt = DateTime.UtcNow;
                await _context.SaveChangesAsync();

                var chat = await _context.Chats.FindAsync(chatId);

                if (chat != null && chat.ChatType == "Private")
                {
                    _context.Chats.Remove(chat);
                    await _context.SaveChangesAsync();

                }

                _logger.LogInformation("Removed user {UserId} from chat {ChatId}", userId, chatId);
                return true;
            }

            _logger.LogWarning("Attempted to remove user {UserId} from chat {ChatId} but participant not found", userId, chatId);
            return false;
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging
            _logger.LogError(ex, "Error removing user {UserId} from meeting chat {ChatId}", userId, chatId);
            return false;
        }
    }

    /// <summary>
    /// Delete meeting and associated chat
    /// </summary>
    public async Task<bool> DeleteMeetingWithChat(long meetingId)
    {
        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Chat)
                .FirstOrDefaultAsync(m => m.Id == meetingId);

            if (meeting == null)
            {
                _logger.LogWarning("Attempted to delete non-existent meeting {MeetingId}", meetingId);
                return false;
            }

            // Mark meeting as inactive
            meeting.IsActive = false;

            // Mark chat as inactive if exists and mark all participants as left
            if (meeting.Chat != null)
            {
                meeting.Chat.IsActive = false;

                // ✅ ADDED: Mark all participants as left so they can't type
                var chatParticipants = await _context.ChatParticipants
                    .Where(cp => cp.ChatId == meeting.ChatId && cp.LeftAt == null)
                    .ToListAsync();

                foreach (var participant in chatParticipants)
                {
                    participant.LeftAt = DateTime.UtcNow;
                }

                _logger.LogInformation("Deactivated chat {ChatId} and marked {Count} participants as left for deleted meeting {MeetingId}",
                                      meeting.ChatId, chatParticipants.Count, meetingId);
            }

            await _context.SaveChangesAsync();
            return true;
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging
            _logger.LogError(ex, "Error deleting meeting {MeetingId} with chat", meetingId);
            return false;
        }
    }
}