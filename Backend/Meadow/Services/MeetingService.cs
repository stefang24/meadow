using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Services;

public class MeetingService
{
    private readonly MeadowDbContext _context;
    private readonly FirebaseService _firebaseService;
    private readonly ILogger<MeetingService> _logger;

    public MeetingService(
        MeadowDbContext context,
        FirebaseService firebaseService,
        ILogger<MeetingService> logger)
    {
        _context = context;
        _firebaseService = firebaseService;
        _logger = logger;
    }

    /// <summary>
    /// Get matched users for a meeting based on interests, gender, and exclusions
    /// </summary>
    public async Task<List<MatchedUserDto>> GetMatchedUsersForMeeting(
        long currentUserId,
        List<long> interestIds,
        int? preferredGender,
        long? facultyStudyProgramId)
    {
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

            // Combine all excluded user IDs
            var excludedUserIds = blockedUserIds.Concat(bannedUserIds).Append(currentUserId).Distinct().ToList();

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

            return result;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting matched users for meeting");
            return new List<MatchedUserDto>();
        }
    }

    /// <summary>
    /// Create a chat for the meeting
    /// </summary>
    public async Task<long?> CreateMeetingChat(Meeting meeting, List<long> participantUserIds)
    {
        try
        {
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
            }

            await _context.SaveChangesAsync();

            return chat.ChatId;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error creating meeting chat");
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
            var notificationTitle = "Meeting Invitation";
            var notificationBody = $"{creatorName} invited you to \"{meeting.Title}\"";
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
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error sending invitation notifications");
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
            return true;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error adding user to meeting chat");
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

                if (chat.ChatType == "Private")
                {
                    _context.Chats.Remove(chat);
                    await _context.SaveChangesAsync();
                }

                return true;
            }

            return false;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error removing user from meeting chat");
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
                return false;

            // Mark meeting as inactive
            meeting.IsActive = false;

            // Mark chat as inactive if exists
            if (meeting.Chat != null)
            {
                meeting.Chat.IsActive = false;
            }

            await _context.SaveChangesAsync();
            return true;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error deleting meeting with chat");
            return false;
        }
    }
}