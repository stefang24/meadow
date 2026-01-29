using Meadow.Context;
using Meadow.Hubs;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace Meadow.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize]
public class MeetingsController : ControllerBase
{
    private readonly MeadowDbContext _context;
    private readonly MeetingService _meetingService;
    private readonly FirebaseService _firebaseService;
    private readonly ILogger<MeetingsController> _logger;
    private readonly IHubContext<ChatHub> _hubContext;

    public MeetingsController(
        MeadowDbContext context,
        MeetingService meetingService,
        FirebaseService firebaseService,
        ILogger<MeetingsController> logger,
        IHubContext<ChatHub> hubContext)
    {
        _context = context;
        _meetingService = meetingService;
        _firebaseService = firebaseService;
        _logger = logger;
        _hubContext = hubContext;
    }

    private long GetCurrentUserId()
    {
        var userIdClaim = User.FindFirst("userId")?.Value
                       ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
        return long.TryParse(userIdClaim, out var userId) ? userId : 0;
    }

    /// <summary>
    /// Create a new meeting
    /// POST /api/meetings
    /// </summary>
    [HttpPost]
    public async Task<IActionResult> CreateMeeting([FromBody] CreateMeetingRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            // Validation
            if (request.IsOnline && string.IsNullOrWhiteSpace(request.OnlineMeetingLink))
                return BadRequest("Online meeting link is required for online meetings");

            if (!request.IsOnline && string.IsNullOrWhiteSpace(request.Location))
                return BadRequest("Location is required for in-person meetings");

            if (request.MeetingFormat == 0 && request.ParticipantsCount != 2)
                return BadRequest("One-on-one meetings must have exactly 2 participants");

            if (request.MeetingVisibility == "Private" && (request.InvitedUserIds == null || !request.InvitedUserIds.Any()))
                return BadRequest("Private meetings must have at least one invited user");

            // ✅ Parse and convert to UTC
            DateTime meetingDate;
            TimeSpan startTime;
            TimeSpan endTime;

            try
            {
                meetingDate = DateTime.Parse(request.MeetingDate);
                // Ensure UTC
                if (meetingDate.Kind == DateTimeKind.Unspecified)
                {
                    meetingDate = DateTime.SpecifyKind(meetingDate, DateTimeKind.Utc);
                }

                startTime = TimeSpan.Parse(request.StartTime);
                endTime = TimeSpan.Parse(request.EndTime);
            }
            catch (FormatException ex)
            {
                return BadRequest($"Invalid date/time format: {ex.Message}");
            }

            var validInterestIds = await _context.Interests
            .Where(i => request.InterestIds.Contains(i.Id))
            .Select(i => i.Id)
            .ToListAsync();

            if (validInterestIds.Count != request.InterestIds.Count)
            {
                var invalidIds = request.InterestIds.Except(validInterestIds).ToList();
                _logger.LogWarning("CreateMeeting called with invalid interest IDs: {InvalidIds}", string.Join(",", invalidIds));
                return BadRequest($"Invalid interest IDs: {string.Join(", ", invalidIds)}");
            }

            // Create meeting
            var meeting = new Meeting
            {
                Title = request.Title,
                MeetingVisibility = request.MeetingVisibility,
                MeetingFormat = request.MeetingFormat,
                PreferredGender = request.PreferredGender,
                ParticipantsCount = request.ParticipantsCount,
                MeetingDate = meetingDate, // ✅ Now UTC
                StartTime = startTime,
                EndTime = endTime,
                IsOnline = request.IsOnline,
                Location = request.Location,
                OnlineMeetingLink = request.OnlineMeetingLink,
                FacultyStudyProgramId = request.FacultyStudyProgramId,
                CreatorUserId = currentUserId,
                CreatedAt = DateTime.UtcNow, // ✅ Already UTC
                IsActive = true
            };

            // Add interests
            foreach (var interestId in request.InterestIds)
            {
                meeting.MeetingInterests.Add(new MeetingInterest
                {
                    InterestId = interestId
                });
            }

            // Add creator as first participant
            meeting.Participants.Add(new MeetingParticipant
            {
                UserId = currentUserId,
                JoinedAt = DateTime.UtcNow,
                IsActive = true
            });

            _context.Meetings.Add(meeting);
            await _context.SaveChangesAsync(); // ✅ Should work now

            // Handle invitations for private meetings or one-on-one
            if (request.MeetingVisibility == "Private" && request.InvitedUserIds != null && request.InvitedUserIds.Any())
            {
                var invitations = request.InvitedUserIds.Select(userId => new MeetingInvitation
                {
                    MeetingId = meeting.Id,
                    InvitedUserId = userId,
                    InvitedAt = DateTime.UtcNow,
                    Status = "Pending"
                }).ToList();

                _context.MeetingInvitations.AddRange(invitations);
                await _context.SaveChangesAsync();

                // Send notifications
                var creator = await _context.Users.FindAsync(currentUserId);
                await _meetingService.SendInvitationNotifications(
                    meeting,
                    request.InvitedUserIds,
                    $"{creator.FirstName} {creator.LastName}"
                );
            }

            // For group meetings, create chat immediately
            if (meeting.MeetingFormat == 1)
            {
                var chatId = await _meetingService.CreateMeetingChat(meeting, new List<long> { currentUserId });
                if (chatId.HasValue)
                {
                    meeting.ChatId = chatId.Value;
                    await _context.SaveChangesAsync();
                }
            }

            return Ok(new
            {
                meetingId = meeting.Id,
                message = "Meeting created successfully"
            });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error creating meeting");
            return StatusCode(500, "Error creating meeting");
        }
    }

    /// <summary>
    /// Get all public meetings
    /// GET /api/meetings/public
    /// 
    /// ✅ UPDATED: Filters out meetings where current user is already a participant or was kicked
    /// </summary>
    [HttpGet("public")]
    public async Task<IActionResult> GetPublicMeetings()
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meetings = await _context.Meetings
                .Where(m => m.IsActive && m.MeetingVisibility == "Public")
                .Include(m => m.Creator)
                .Include(m => m.MeetingInterests)
                    .ThenInclude(mi => mi.Interest)
                .Include(m => m.Participants)
                    .ThenInclude(p => p.User)
                .Include(m => m.Invitations)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

            // ✅ UPDATED: Filter out past meetings, full meetings, kicked meetings, AND meetings where user is already participant
            meetings = meetings
                .Where(m => !IsPastMeeting(m))
                .Where(m =>
                {
                    var activeParticipants = m.Participants.Count(p => p.IsActive);
                    return activeParticipants < m.ParticipantsCount;
                })
                // ✅ NEW: Filter out meetings where user was kicked
                .Where(m => !m.Invitations.Any(i => i.InvitedUserId == currentUserId && i.Status == "Kicked"))
                .ToList();

            var response = meetings.Select(m => MapToMeetingResponse(m, currentUserId)).ToList();

            return Ok(response);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting public meetings");
            return StatusCode(500, "Error fetching meetings");
        }
    }

    /// <summary>
    /// Get meetings available for inviting a specific user
    /// GET /api/meetings/available-for-invite/{userId}
    /// 
    /// ✅ Applies reinvitation rules:
    /// - PUBLIC: Shows meetings where user left (can reinvite) or was never invited
    /// - PRIVATE: Only shows meetings where user was never invited
    /// </summary>
    [HttpGet("available-for-invite/{userId}")]
    public async Task<IActionResult> GetMeetingsAvailableForInvite(long userId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meetings = await _context.Meetings
                .Where(m => m.IsActive && m.CreatorUserId == currentUserId)
                .Include(m => m.Creator)
                .Include(m => m.MeetingInterests)
                    .ThenInclude(mi => mi.Interest)
                .Include(m => m.Participants)
                    .ThenInclude(p => p.User)
                .Include(m => m.Invitations)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

            // ✅ UPDATED: Filter meetings based on meeting visibility and invitation status
            var availableMeetings = meetings
                .Where(m => {
                    // Check if past
                    if (IsPastMeeting(m)) return false;

                    // Check if full
                    var activeParticipants = m.Participants.Count(p => p.IsActive);
                    if (activeParticipants >= m.ParticipantsCount) return false;

                    // Check if user already participant
                    if (m.Participants.Any(p => p.UserId == userId && p.IsActive)) return false;

                    // ✅ NEW: Check invitation status based on meeting visibility
                    if (m.MeetingVisibility == "Public")
                    {
                        // For PUBLIC: Can invite if no invitation OR invitation status is "Left"
                        // Cannot invite if: Pending, Accepted, Declined, Kicked
                        var invitation = m.Invitations.FirstOrDefault(i => i.InvitedUserId == userId);
                        if (invitation != null && invitation.Status != "Left")
                        {
                            return false; // Already invited with active status (not Left) or kicked
                        }
                    }
                    else // Private
                    {
                        // For PRIVATE: Cannot invite if ANY invitation exists (any status including Kicked)
                        if (m.Invitations.Any(i => i.InvitedUserId == userId))
                        {
                            return false; // Already invited, cannot reinvite
                        }
                    }

                    return true;
                })
                .ToList();

            var response = availableMeetings
                .Select(m => MapToMeetingResponse(m, currentUserId))
                .Where(r => r != null)
                .ToList();

            return Ok(response);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting available meetings for invite");
            return StatusCode(500, "Error fetching meetings");
        }
    }

    /// <summary>
    /// Get meetings created by current user
    /// GET /api/meetings/my-meetings
    /// </summary>
    [HttpGet("my-meetings")]
    public async Task<IActionResult> GetMyMeetings()
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meetings = await _context.Meetings
                .Where(m => m.IsActive && m.CreatorUserId == currentUserId)
                .Include(m => m.Creator)
                .Include(m => m.MeetingInterests)
                    .ThenInclude(mi => mi.Interest)
                .Include(m => m.Participants)
                    .ThenInclude(p => p.User)
                .Include(m => m.Invitations)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

            // ✅ ADDED: Filter out past meetings but keep full ones (user needs to manage their meetings)
            meetings = meetings.Where(m => !IsPastMeeting(m)).ToList(); //Remove if it doesnt need to filter out past

            var response = meetings
            .Select(m => MapToMeetingResponse(m, currentUserId))
            .Where(r => r != null)
            .ToList();

            return Ok(response);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting my meetings");
            return StatusCode(500, "Error fetching meetings");
        }
    }

    /// <summary>
    /// Get meetings where current user is a participant
    /// GET /api/meetings/joined
    /// </summary>
    [HttpGet("joined")]
    public async Task<IActionResult> GetJoinedMeetings()
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meetings = await _context.Meetings
                .Where(m => m.IsActive &&
                       m.CreatorUserId != currentUserId && // ✅ DODATO: Isključi svoje sastanke
                       m.Participants.Any(p => p.UserId == currentUserId && p.IsActive) &&
                       // ✅ NEW: Exclude meetings where user was kicked
                       !m.Invitations.Any(i => i.InvitedUserId == currentUserId && i.Status == "Kicked"))
                .Include(m => m.Creator)
                .Include(m => m.MeetingInterests)
                    .ThenInclude(mi => mi.Interest)
                .Include(m => m.Participants)
                    .ThenInclude(p => p.User) // ✅ DODATO: Učitaj User podatke
                .Include(m => m.Invitations)  // ✅ DODATO: Učitaj Invitations
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

            var response = meetings
            .Select(m => MapToMeetingResponse(m, currentUserId))
            .Where(r => r != null)
            .ToList();

            return Ok(response);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting joined meetings");
            return StatusCode(500, "Error fetching meetings");
        }
    }

    /// <summary>
    /// Get meeting by ID
    /// GET /api/meetings/{meetingId}
    /// ✅ NEW: Prevents kicked users from accessing meeting details
    /// </summary>
    [HttpGet("{meetingId}")]
    public async Task<IActionResult> GetMeeting(long meetingId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meeting = await _context.Meetings
                .Where(m => m.Id == meetingId && m.IsActive)
                .Include(m => m.Creator)
                .Include(m => m.MeetingInterests)
                    .ThenInclude(mi => mi.Interest)
                .Include(m => m.Participants)
                    .ThenInclude(p => p.User)
                .Include(m => m.Invitations)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .FirstOrDefaultAsync();

            if (meeting == null)
                return NotFound("Meeting not found");

            // ✅ NEW: Check if user was kicked from this meeting
            var wasKicked = meeting.Invitations
                .Any(i => i.InvitedUserId == currentUserId && i.Status == "Kicked");

            if (wasKicked)
            {
                return Forbid(); // Or return NotFound to hide the fact the meeting exists
            }

            var response = MapToMeetingResponse(meeting, currentUserId);

            return Ok(response);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting meeting");
            return StatusCode(500, "Error fetching meeting");
        }
    }

    /// <summary>
    /// Update meeting
    /// PUT /api/meetings/{meetingId}
    /// </summary>
    [HttpPut("{meetingId}")]
    public async Task<IActionResult> UpdateMeeting(long meetingId, [FromBody] UpdateMeetingRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.MeetingInterests)
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
                return NotFound("Meeting not found");

            if (meeting.CreatorUserId != currentUserId)
                return Forbid();

            // Validation
            if (request.IsOnline && string.IsNullOrWhiteSpace(request.OnlineMeetingLink))
                return BadRequest("Online meeting link is required for online meetings");

            if (!request.IsOnline && string.IsNullOrWhiteSpace(request.Location))
                return BadRequest("Location is required for in-person meetings");

            // ✅ Parse and convert to UTC
            DateTime meetingDate;
            TimeSpan startTime;
            TimeSpan endTime;

            try
            {
                meetingDate = DateTime.Parse(request.MeetingDate);
                if (meetingDate.Kind == DateTimeKind.Unspecified)
                {
                    meetingDate = DateTime.SpecifyKind(meetingDate, DateTimeKind.Utc);
                }

                startTime = TimeSpan.Parse(request.StartTime);
                endTime = TimeSpan.Parse(request.EndTime);
            }
            catch (FormatException ex)
            {
                return BadRequest($"Invalid date/time format: {ex.Message}");
            }

            var currentParticipants = await _context.MeetingParticipants
            .CountAsync(mp => mp.MeetingId == meetingId && mp.IsActive);

            if (request.ParticipantsCount < currentParticipants)
            {
                return BadRequest($"Ne možete smanjiti kapacitet ispod trenutnog broja učesnika ({currentParticipants})");
            }

            if (meeting.ChatId != null && meeting.MeetingFormat == 1)
            {
                var chat = await _context.Chats.FindAsync(meeting.ChatId);
                if (chat != null)
                {
                    chat.ChatName = request.Title;
                }
            }

            // Update meeting
            meeting.Title = request.Title;
            meeting.PreferredGender = request.PreferredGender;
            meeting.MeetingDate = meetingDate; // ✅ Now UTC
            meeting.StartTime = startTime;
            meeting.EndTime = endTime;
            meeting.ParticipantsCount = request.ParticipantsCount;
            meeting.IsOnline = request.IsOnline;
            meeting.Location = request.Location;
            meeting.OnlineMeetingLink = request.OnlineMeetingLink;

            // Update interests
            _context.MeetingInterests.RemoveRange(meeting.MeetingInterests);
            meeting.MeetingInterests.Clear();

            foreach (var interestId in request.InterestIds)
            {
                meeting.MeetingInterests.Add(new MeetingInterest
                {
                    MeetingId = meetingId,
                    InterestId = interestId
                });
            }

            await _context.SaveChangesAsync();

            return Ok(new { message = "Meeting updated successfully" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error updating meeting");
            return StatusCode(500, "Error updating meeting");
        }
    }

    /// <summary>
    /// Delete meeting
    /// DELETE /api/meetings/{meetingId}
    /// </summary>
    [HttpDelete("{meetingId}")]
    public async Task<IActionResult> DeleteMeeting(long meetingId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meeting = await _context.Meetings
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
                return NotFound("Meeting not found");

            if (meeting.CreatorUserId != currentUserId)
                return Forbid();

            var success = await _meetingService.DeleteMeetingWithChat(meetingId);

            if (success)
                return Ok(new { message = "Meeting deleted successfully" });
            else
                return StatusCode(500, "Error deleting meeting");
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error deleting meeting");
            return StatusCode(500, "Error deleting meeting");
        }
    }

    /// <summary>
    /// Join a public meeting
    /// POST /api/meetings/{meetingId}/join
    /// 
    /// ✅ UPDATED: Automatically creates/updates invitation with "Accepted" status when joining
    /// </summary>
    [HttpPost("{meetingId}/join")]
    public async Task<IActionResult> JoinMeeting(long meetingId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        // ✅ FIXED: Use transaction to prevent race conditions
        using var transaction = await _context.Database.BeginTransactionAsync();

        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Participants)
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
            {
                await transaction.RollbackAsync();
                return NotFound("Meeting not found");
            }

            if (meeting.MeetingVisibility != "Public")
            {
                await transaction.RollbackAsync();
                return BadRequest("Cannot join private meetings directly");
            }

            // Check if already a participant
            var existingParticipant = meeting.Participants
                .FirstOrDefault(p => p.UserId == currentUserId);

            if (existingParticipant != null && existingParticipant.IsActive)
            {
                await transaction.RollbackAsync();
                return BadRequest("You are already a participant");
            }

            // ✅ FIXED: Re-check count within transaction for thread safety
            var activeParticipantsCount = meeting.Participants.Count(p => p.IsActive);
            if (activeParticipantsCount >= meeting.ParticipantsCount)
            {
                await transaction.RollbackAsync();
                return BadRequest("Meeting is full");
            }

            // Add participant
            if (existingParticipant != null)
            {
                // Reactivate
                existingParticipant.IsActive = true;
                existingParticipant.JoinedAt = DateTime.UtcNow;
            }
            else
            {
                _context.MeetingParticipants.Add(new MeetingParticipant
                {
                    MeetingId = meetingId,
                    UserId = currentUserId,
                    JoinedAt = DateTime.UtcNow,
                    IsActive = true
                });
            }

            await _context.SaveChangesAsync();
            await transaction.CommitAsync();

            // Add to chat if exists (outside transaction)
            if (meeting.ChatId.HasValue)
            {
                await _meetingService.AddUserToMeetingChat(meeting.ChatId.Value, currentUserId);
            }

            // ✅ UPDATED: Auto-create/update invitation with "Accepted" status when joining
            try
            {
                var invitation = await _context.MeetingInvitations
                    .FirstOrDefaultAsync(i =>
                        i.MeetingId == meetingId &&
                        i.InvitedUserId == currentUserId
                    );

                if (invitation != null)
                {
                    // Update existing invitation to Accepted
                    var previousStatus = invitation.Status;
                    invitation.Status = "Accepted";
                    invitation.RespondedAt = DateTime.UtcNow;
                    await _context.SaveChangesAsync();

                    _logger.LogInformation("Updated invitation {InvitationId} from '{PreviousStatus}' to 'Accepted' when user {UserId} joined meeting {MeetingId}",
                                          invitation.Id, previousStatus, currentUserId, meetingId);
                }
                else
                {
                    // No invitation exists, create one with Accepted status (for public meetings joined directly)
                    var newInvitation = new MeetingInvitation
                    {
                        MeetingId = meetingId,
                        InvitedUserId = currentUserId,
                        InvitedAt = DateTime.UtcNow,
                        Status = "Accepted",
                        RespondedAt = DateTime.UtcNow
                    };
                    _context.MeetingInvitations.Add(newInvitation);
                    await _context.SaveChangesAsync();

                    _logger.LogInformation("Created new invitation with 'Accepted' status when user {UserId} joined public meeting {MeetingId}",
                                          currentUserId, meetingId);
                }
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error updating/creating invitation status when joining meeting");
                // Don't fail the operation if this fails
            }


            _logger.LogInformation("User {UserId} successfully joined meeting {MeetingId}", currentUserId, meetingId);
            return Ok(new { message = "Successfully joined the meeting" });
        }
        catch (Exception ex)
        {
            await transaction.RollbackAsync();
            _logger.LogError(ex, "Error joining meeting {MeetingId} for user {UserId}", meetingId, currentUserId);
            return StatusCode(500, "Error joining meeting");
        }
    }

    /// <summary>
    /// Leave a meeting
    /// POST /api/meetings/{meetingId}/leave
    /// 
    /// ✅ BUG FIX #8: Properly sets invitation.Status to "Left"
    /// - Loads invitation before making changes
    /// - Updates both participant and invitation in single transaction
    /// - Moves chat removal after DB update to prevent blocking
    /// </summary>
    [HttpPost("{meetingId}/leave")]
    public async Task<IActionResult> LeaveMeeting(long meetingId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Participants)
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
                return NotFound("Meeting not found");

            if (meeting.CreatorUserId == currentUserId)
                return BadRequest("Creator cannot leave the meeting. Delete it instead.");

            var participant = meeting.Participants
                .FirstOrDefault(p => p.UserId == currentUserId && p.IsActive);

            if (participant == null)
                return BadRequest("You are not a participant of this meeting");

            // ✅ FIX: Load invitation BEFORE making changes
            var invitation = await _context.MeetingInvitations
                .FirstOrDefaultAsync(mi => mi.MeetingId == meetingId && mi.InvitedUserId == currentUserId);

            // ✅ FIX: Update both participant and invitation status together
            participant.IsActive = false;

            if (invitation != null)
            {
                invitation.Status = "Left";
                _logger.LogInformation("Setting invitation {InvitationId} status to 'Left' for user {UserId}",
                                      invitation.Id, currentUserId);
            }
            else
            {
                _logger.LogInformation("No invitation found for user {UserId} in meeting {MeetingId} (may have joined publicly)",
                                      currentUserId, meetingId);
            }

            // ✅ FIX: Save both changes in single transaction
            await _context.SaveChangesAsync();

            _logger.LogInformation("User {UserId} left meeting {MeetingId}. Participant deactivated, invitation status updated",
                                  currentUserId, meetingId);

            // ✅ FIX: Remove from chat AFTER database updates succeed
            if (meeting.ChatId.HasValue)
            {
                try
                {
                    await _meetingService.RemoveUserFromMeetingChat(meeting.ChatId.Value, currentUserId);
                }
                catch (Exception chatEx)
                {
                    // Don't fail the whole operation if chat removal fails
                    _logger.LogError(chatEx, "Error removing user {UserId} from chat {ChatId} after leaving meeting {MeetingId}. " +
                                            "User has been removed from meeting but may still see chat.",
                                    currentUserId, meeting.ChatId.Value, meetingId);
                }
            }

            return Ok(new { message = "Successfully left the meeting" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error leaving meeting {MeetingId} for user {UserId}", meetingId, currentUserId);
            return StatusCode(500, "Error leaving meeting");
        }
    }

    /// <summary>
    /// Get matched users for a meeting
    /// POST /api/meetings/matched-users
    /// </summary>
    [HttpPost("matched-users")]
    public async Task<IActionResult> GetMatchedUsers([FromBody] CreateMeetingRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var matchedUsers = await _meetingService.GetMatchedUsersForMeeting(
                currentUserId,
                request.InterestIds,
                request.PreferredGender,
                request.FacultyStudyProgramId
            );

            return Ok(matchedUsers);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting matched users");
            return StatusCode(500, "Error getting matched users");
        }
    }

    /// <summary>
    /// Invite users to a meeting
    /// POST /api/meetings/{meetingId}/invite
    /// 
    /// ✅ REINVITATION RULES:
    /// PUBLIC meetings: Can ONLY reinvite users who LEFT the meeting (status changes back to Pending)
    ///                  Cannot invite: Pending, Accepted, Declined, or Kicked status
    /// PRIVATE meetings: Cannot reinvite anyone who already has ANY invitation (any status)
    /// ✅ KICKED USERS: Cannot be reinvited to any meeting (Public or Private)
    /// </summary>
    [HttpPost("{meetingId}/invite")]
    public async Task<IActionResult> InviteUsers(long meetingId, [FromBody] InviteUsersRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        // ✅ FIXED: Use transaction to prevent race conditions
        using var transaction = await _context.Database.BeginTransactionAsync();

        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Invitations)
                .Include(m => m.Participants)
                .FirstOrDefaultAsync(m => m.Id == meetingId);

            if (meeting == null)
            {
                await transaction.RollbackAsync();
                return NotFound("Meeting not found");
            }

            if (meeting.CreatorUserId != currentUserId)
            {
                await transaction.RollbackAsync();
                return Forbid();
            }

            // ✅ FIXED: Re-check count within transaction
            var activeParticipantsCount = meeting.Participants.Count(p => p.IsActive);
            var availableSlots = meeting.ParticipantsCount - activeParticipantsCount;

            if (request.UserIds.Count > availableSlots)
            {
                await transaction.RollbackAsync();
                return BadRequest($"Cannot invite {request.UserIds.Count} users. Only {availableSlots} slots available.");
            }

            // ✅ NEW: Check if any users were previously kicked
            var kickedUsers = meeting.Invitations
                .Where(i => request.UserIds.Contains(i.InvitedUserId) && i.Status == "Kicked")
                .ToList();

            if (kickedUsers.Any())
            {
                await transaction.RollbackAsync();

                var kickedUserNames = await _context.Users
                    .Where(u => kickedUsers.Select(k => k.InvitedUserId).Contains(u.Id))
                    .Select(u => $"{u.FirstName} {u.LastName}")
                    .ToListAsync();

                return BadRequest(new
                {
                    message = "Cannot invite users who were previously kicked from this meeting",
                    kickedUsers = kickedUserNames
                });
            }

            // ✅ UPDATED: Filter based on meeting visibility and invitation status
            List<long> newInvites;

            if (meeting.MeetingVisibility == "Public")
            {
                // For PUBLIC meetings: Can only reinvite users who LEFT
                // Cannot invite: Pending, Accepted, Declined, Kicked
                var usersWithActiveInvitations = meeting.Invitations
                    .Where(i => i.Status != "Left")
                    .Select(i => i.InvitedUserId)
                    .ToList();

                newInvites = request.UserIds
                    .Where(id => !usersWithActiveInvitations.Contains(id))
                    .ToList();
            }
            else // Private meeting
            {
                // For PRIVATE meetings: Cannot reinvite anyone who already has ANY invitation
                var alreadyInvitedUserIds = meeting.Invitations
                    .Select(i => i.InvitedUserId)
                    .ToList();

                newInvites = request.UserIds
                    .Where(id => !alreadyInvitedUserIds.Contains(id))
                    .ToList();
            }

            if (!newInvites.Any())
            {
                await transaction.RollbackAsync();

                if (meeting.MeetingVisibility == "Public")
                {
                    return BadRequest("Selected users have already been invited or haven't left the meeting yet");
                }
                else
                {
                    return BadRequest("All selected users have already been invited to this private meeting");
                }
            }

            // ✅ UPDATED: Create new invitations AND update Left ones for public meetings
            var invitations = new List<MeetingInvitation>();

            if (meeting.MeetingVisibility == "Public")
            {
                // For public meetings: Update Left invitations back to Pending
                var leftInvitations = meeting.Invitations
                    .Where(i => newInvites.Contains(i.InvitedUserId) && i.Status == "Left")
                    .ToList();

                foreach (var leftInvite in leftInvitations)
                {
                    leftInvite.Status = "Pending";
                    leftInvite.InvitedAt = DateTime.UtcNow;
                    leftInvite.RespondedAt = null;
                    _logger.LogInformation("Reinviting user {UserId} to public meeting {MeetingId} - updating Left invitation {InvitationId} to Pending",
                                          leftInvite.InvitedUserId, meetingId, leftInvite.Id);
                }

                // Create invitations for users who were never invited
                var usersNeverInvited = newInvites
                    .Where(userId => !meeting.Invitations.Any(i => i.InvitedUserId == userId))
                    .ToList();

                invitations = usersNeverInvited.Select(userId => new MeetingInvitation
                {
                    MeetingId = meetingId,
                    InvitedUserId = userId,
                    InvitedAt = DateTime.UtcNow,
                    Status = "Pending"
                }).ToList();

                if (invitations.Any())
                {
                    _context.MeetingInvitations.AddRange(invitations);
                }
            }
            else
            {
                // For private meetings: Only create new invitations (no reinvites)
                invitations = newInvites.Select(userId => new MeetingInvitation
                {
                    MeetingId = meetingId,
                    InvitedUserId = userId,
                    InvitedAt = DateTime.UtcNow,
                    Status = "Pending"
                }).ToList();

                _context.MeetingInvitations.AddRange(invitations);
            }

            await _context.SaveChangesAsync();
            await transaction.CommitAsync();

            // Send notifications (outside transaction)
            var creator = await _context.Users.FindAsync(currentUserId);
            await _meetingService.SendInvitationNotifications(
                meeting,
                newInvites,
                $"{creator.FirstName} {creator.LastName}"
            );

            _logger.LogInformation("User {UserId} invited {InviteCount} users to meeting {MeetingId}",
                                  currentUserId, newInvites.Count, meetingId);
            return Ok(new { message = $"Successfully invited {newInvites.Count} users" });
        }
        catch (Exception ex)
        {
            await transaction.RollbackAsync();
            _logger.LogError(ex, "Error inviting users to meeting {MeetingId}", meetingId);
            return StatusCode(500, "Error inviting users");
        }
    }

    /// <summary>
    /// Kick a user from a meeting (creator only)
    /// POST /api/meetings/{meetingId}/kick/{userId}
    /// </summary>
    [HttpPost("{meetingId}/kick/{userId}")]
    public async Task<IActionResult> KickUserFromMeeting(long meetingId, long userId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        using var transaction = await _context.Database.BeginTransactionAsync();
        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Participants)
                .Include(m => m.Invitations)
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
                return NotFound("Meeting not found");

            if (meeting.CreatorUserId != currentUserId)
                return Forbid("Only the meeting creator can kick participants");

            if (userId == currentUserId)
                return BadRequest("You cannot kick yourself from the meeting");

            var participant = meeting.Participants.FirstOrDefault(p => p.UserId == userId && p.IsActive);
            if (participant == null)
                return BadRequest("User is not an active participant");

            participant.IsActive = false;

            var invitation = meeting.Invitations.FirstOrDefault(i => i.InvitedUserId == userId);
            if (invitation != null)
            {
                invitation.Status = "Kicked";
            }
            else
            {
                _context.MeetingInvitations.Add(new MeetingInvitation
                {
                    MeetingId = meetingId,
                    InvitedUserId = userId,
                    InvitedAt = DateTime.UtcNow,
                    Status = "Kicked"
                });
            }

            await _context.SaveChangesAsync();
            await transaction.CommitAsync();

            if (meeting.ChatId.HasValue)
            {
                await _meetingService.RemoveUserFromMeetingChat(meeting.ChatId.Value, userId);
            }

            try
            {
                await _firebaseService.SendNotificationToMultipleUsers(
                    new List<long> { userId },
                    "Uklonjen iz sastanka",
                    $"Uklonjen si iz sastanka \"{meeting.Title}\"",
                    new Dictionary<string, string>
                    {
                    { "type", "kicked_from_meeting" },
                    { "meetingId", meetingId.ToString() }
                    }
                );
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error sending kick notification");
            }

            _logger.LogInformation("User {KickedUserId} was kicked from meeting {MeetingId} by creator {CreatorId}",
                                  userId, meetingId, currentUserId);

            return Ok(new { message = "User kicked from meeting successfully" });
        }
        catch (Exception ex)
        {
            await transaction.RollbackAsync();
            _logger.LogError(ex, "Error kicking user {UserId} from meeting {MeetingId}", userId, meetingId);
            return StatusCode(500, "Error kicking user from meeting");
        }
    }

    // ========================================
    // FIXED GET MY INVITATIONS ENDPOINT
    // ========================================

    /// <summary>
    /// Get my meeting invitations
    /// GET /api/meetings/invitations
    /// 
    /// ✅ BUG FIX #7: Filters out invitations for deleted meetings
    /// ✅ BUG FIX #8: Keeps "Left" status invitations for history
    /// ✅ NEW: Filters out "Kicked" invitations (user should not see meetings they were kicked from)
    /// </summary>
    [HttpGet("invitations")]
    public async Task<IActionResult> GetMyInvitations()
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var invitations = await _context.MeetingInvitations
                .Where(i => i.InvitedUserId == currentUserId)
                // ✅ FIX BUG #7: Only include invitations for active meetings
                .Where(i => i.Meeting.IsActive == true)
                // ✅ NEW: Exclude kicked invitations
                .Where(i => i.Status != "Kicked")
                // ✅ NO FILTER on other Status - keep all statuses including "Left" for history
                .Include(i => i.Meeting)
                    .ThenInclude(m => m.Creator)
                .OrderByDescending(i => i.InvitedAt)
                .Select(i => new MeetingInvitationDto
                {
                    Id = i.Id,
                    MeetingId = i.MeetingId,
                    MeetingTitle = i.Meeting.Title,
                    MeetingDate = i.Meeting.MeetingDate,
                    StartTime = i.Meeting.StartTime,
                    InvitedByUserId = i.Meeting.CreatorUserId,
                    InvitedByName = i.Meeting.Creator.FirstName + " " + i.Meeting.Creator.LastName,
                    InvitedByPicture = i.Meeting.Creator.Picture,
                    InvitedAt = i.InvitedAt,
                    Status = i.Status  // Will be "Pending", "Accepted", "Declined", or "Left" (not "Kicked")
                })
                .ToListAsync();

            _logger.LogInformation("Retrieved {Count} invitations for user {UserId} (excludes kicked, includes all other statuses)",
                                  invitations.Count, currentUserId);
            return Ok(invitations);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting invitations for user {UserId}", currentUserId);
            return StatusCode(500, "Error fetching invitations");
        }
    }

    /// <summary>
    /// Respond to a meeting invitation
    /// POST /api/meetings/invitations/{invitationId}/respond
    /// 
    /// ✅ BUG FIX #7: Validates meeting is still active before allowing response
    /// ✅ UPDATED: Allows accepting invitations with "Left" status (rejoining)
    /// </summary>
    [HttpPost("invitations/{invitationId}/respond")]
    public async Task<IActionResult> RespondToInvitation(long invitationId, [FromBody] RespondToInvitationRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        using var transaction = await _context.Database.BeginTransactionAsync();

        try
        {
            var invitation = await _context.MeetingInvitations
                .Include(i => i.Meeting)
                    .ThenInclude(m => m.Participants)
                .FirstOrDefaultAsync(i => i.Id == invitationId && i.InvitedUserId == currentUserId);

            if (invitation == null)
            {
                await transaction.RollbackAsync();
                return NotFound("Invitation not found");
            }

            if (invitation.Status == "Kicked")
            {
                return BadRequest(new
                {
                    message = "You were removed from this meeting and cannot rejoin",
                    reason = "kicked"
                });
            }

            // ✅ FIX BUG #7: Check if meeting is still active
            if (!invitation.Meeting.IsActive)
            {
                await transaction.RollbackAsync();
                _logger.LogWarning("User {UserId} tried to respond to invitation {InvitationId} for deleted meeting {MeetingId}",
                                  currentUserId, invitationId, invitation.MeetingId);

                return BadRequest(new
                {
                    message = "This meeting has been deleted by the creator",
                    reason = "meeting_deleted"
                });
            }

            // ✅ UPDATED: Allow accepting invitations with "Pending" or "Left" status
            if (invitation.Status != "Pending" && invitation.Status != "Left")
            {
                await transaction.RollbackAsync();
                return BadRequest("Invitation has already been responded to");
            }

            if (request.Response != "Accepted" && request.Response != "Declined")
            {
                await transaction.RollbackAsync();
                return BadRequest("Invalid response");
            }

            var previousStatus = invitation.Status;

            // Update invitation status
            invitation.Status = request.Response;
            invitation.RespondedAt = DateTime.UtcNow;

            if (request.Response == "Accepted")
            {
                // Check if already a participant (edge case: joined through public link)
                var existingParticipant = invitation.Meeting.Participants
                    .FirstOrDefault(p => p.UserId == currentUserId);

                if (existingParticipant != null && existingParticipant.IsActive)
                {
                    // Already active participant, just update invitation
                    await _context.SaveChangesAsync();
                    await transaction.CommitAsync();

                    _logger.LogInformation("User {UserId} accepted invitation {InvitationId} (previous status: {PreviousStatus}) but was already a participant of meeting {MeetingId}",
                                          currentUserId, invitationId, previousStatus, invitation.MeetingId);

                    return Ok(new { message = "You are already a participant of this meeting" });
                }

                // ✅ Re-check count within transaction for thread safety
                var activeParticipantsCount = invitation.Meeting.Participants.Count(p => p.IsActive);
                if (activeParticipantsCount >= invitation.Meeting.ParticipantsCount)
                {
                    invitation.Status = "Declined";
                    await _context.SaveChangesAsync();
                    await transaction.CommitAsync();

                    _logger.LogWarning("User {UserId} tried to accept invitation {InvitationId} (previous status: {PreviousStatus}) but meeting {MeetingId} is full",
                                      currentUserId, invitationId, previousStatus, invitation.MeetingId);

                    return BadRequest(new
                    {
                        message = "Meeting is now full",
                        reason = "meeting_full"
                    });
                }

                // ✅ UPDATED: Reactivate participant if they had left, or add new participant
                if (existingParticipant != null && !existingParticipant.IsActive)
                {
                    // User had left, reactivate them
                    existingParticipant.IsActive = true;
                    existingParticipant.JoinedAt = DateTime.UtcNow;

                    _logger.LogInformation("Reactivating participant for user {UserId} in meeting {MeetingId} (was inactive)",
                                          currentUserId, invitation.MeetingId);
                }
                else if (existingParticipant == null)
                {
                    // Add as new participant
                    _context.MeetingParticipants.Add(new MeetingParticipant
                    {
                        MeetingId = invitation.MeetingId,
                        UserId = currentUserId,
                        JoinedAt = DateTime.UtcNow,
                        IsActive = true
                    });

                    _logger.LogInformation("Adding new participant for user {UserId} in meeting {MeetingId}",
                                          currentUserId, invitation.MeetingId);
                }

                await _context.SaveChangesAsync();
                await transaction.CommitAsync();

                // Handle chat creation/addition (outside transaction)
                if (invitation.Meeting.ChatId.HasValue)
                {
                    // Add to existing chat
                    await _meetingService.AddUserToMeetingChat(invitation.Meeting.ChatId.Value, currentUserId);
                }
                else if (invitation.Meeting.MeetingFormat == 0) // One-on-one
                {
                    // Create chat now that both users have accepted
                    var participantIds = invitation.Meeting.Participants
                        .Where(p => p.IsActive)
                        .Select(p => p.UserId)
                        .ToList();

                    var chatId = await _meetingService.CreateMeetingChat(invitation.Meeting, participantIds);
                    if (chatId.HasValue)
                    {
                        invitation.Meeting.ChatId = chatId.Value;
                        await _context.SaveChangesAsync();
                    }
                }

                // Send notification to meeting creator
                try
                {
                    var meeting = invitation.Meeting;
                    var acceptingUser = await _context.Users.FindAsync(currentUserId);
                    var acceptingUserName = $"{acceptingUser.FirstName} {acceptingUser.LastName}";

                    var notificationMessage = previousStatus == "Left"
                        ? $"{acceptingUserName} se ponovo pridružio/la sastanku \"{meeting.Title}\""
                        : $"{acceptingUserName} je prihvatio/la pozivnicu za \"{meeting.Title}\"";

                    await _firebaseService.SendNotificationToMultipleUsers(
                        new List<long> { meeting.CreatorUserId },
                        previousStatus == "Left" ? "Korisnik se vratio" : "Pozivnica prihvaćena",
                        notificationMessage,
                        new Dictionary<string, string>
                        {
                        { "type", "invitation_accepted" },
                        { "meetingId", meeting.Id.ToString() },
                        { "userId", currentUserId.ToString() },
                        { "wasRejoining", (previousStatus == "Left").ToString() }
                        }
                    );
                }
                catch (Exception ex)
                {
                    _logger.LogError(ex, "Error sending invitation acceptance notification");
                    // Don't fail the whole operation if notification fails
                }

                _logger.LogInformation("User {UserId} accepted invitation {InvitationId} for meeting {MeetingId} (previous status: {PreviousStatus})",
                                      currentUserId, invitationId, invitation.MeetingId, previousStatus);
            }
            else
            {
                await _context.SaveChangesAsync();
                await transaction.CommitAsync();

                try
                {
                    var meeting = invitation.Meeting;
                    var decliningUser = await _context.Users.FindAsync(currentUserId);
                    var decliningUserName = $"{decliningUser.FirstName} {decliningUser.LastName}";

                    await _firebaseService.SendNotificationToMultipleUsers(
                        new List<long> { meeting.CreatorUserId },
                        "Pozivnica odbijena",
                        $"{decliningUserName} je odbio/la pozivnicu za \"{meeting.Title}\"",
                        new Dictionary<string, string>
                        {
                            { "type", "invitation_declined" },
                            { "meetingId", meeting.Id.ToString() },
                            { "userId", currentUserId.ToString() }
                        }
                    );

                    Console.WriteLine("POSLATA NOTIFFFFFFFFFFFFFFFFFFFFF");
                }
                catch (Exception ex)
                {
                    _logger.LogError(ex, "Error sending invitation declined notification");
                }

                _logger.LogInformation("User {UserId} declined invitation {InvitationId} for meeting {MeetingId}",
                                      currentUserId, invitationId, invitation.MeetingId);
            }

            var responseMessage = previousStatus == "Left" && request.Response == "Accepted"
                ? "Successfully rejoined the meeting"
                : $"Invitation {request.Response.ToLower()}";

            return Ok(new { message = responseMessage });
        }
        catch (Exception ex)
        {
            await transaction.RollbackAsync();
            _logger.LogError(ex, "Error responding to invitation {InvitationId} for user {UserId}", invitationId, currentUserId);
            return StatusCode(500, "Error responding to invitation");
        }
    }

    /// <summary>
    /// Check if meeting has passed
    /// </summary>
    private bool IsPastMeeting(Meeting meeting)
    {
        try
        {
            var meetingDateTime = meeting.MeetingDate.Date.Add(meeting.StartTime);
            return meetingDateTime < DateTime.UtcNow;
        }
        catch
        {
            return false;
        }
    }

    // Helper method to map Meeting entity to MeetingResponse DTO
    private MeetingResponse? MapToMeetingResponse(Meeting meeting, long currentUserId)
    {
        try
        {
            // ✅ FIXED: Validate required data before processing
            if (meeting == null)
            {
                _logger.LogError("MapToMeetingResponse called with null meeting");
                return null;
            }

            if (meeting.Creator == null)
            {
                _logger.LogError("Meeting {MeetingId} has null Creator", meeting.Id);
                return null;
            }

            var activeParticipants = meeting.Participants?.Where(p => p.IsActive).ToList() ?? new List<MeetingParticipant>();
            var isParticipant = activeParticipants.Any(p => p.UserId == currentUserId);
            var myInvitation = meeting.Invitations?.FirstOrDefault(i => i.InvitedUserId == currentUserId);

            return new MeetingResponse
            {
                Id = meeting.Id,
                Title = meeting.Title,
                MeetingVisibility = meeting.MeetingVisibility,
                MeetingFormat = meeting.MeetingFormat,
                PreferredGender = meeting.PreferredGender,
                ParticipantsCount = meeting.ParticipantsCount,
                MeetingDate = meeting.MeetingDate,
                StartTime = meeting.StartTime,
                EndTime = meeting.EndTime,
                IsOnline = meeting.IsOnline,
                Location = meeting.Location,
                OnlineMeetingLink = meeting.OnlineMeetingLink,
                CreatorUserId = meeting.CreatorUserId,
                CreatorName = $"{meeting.Creator.FirstName} {meeting.Creator.LastName}",
                CreatorPicture = meeting.Creator.Picture,
                FacultyStudyProgramId = meeting.FacultyStudyProgramId,
                FacultyName = meeting.FacultyStudyProgram?.Faculty?.Name,
                StudyProgramName = meeting.FacultyStudyProgram?.StudyProgram?.Name,
                ChatId = meeting.ChatId,
                CreatedAt = meeting.CreatedAt,
                IsCreator = meeting.CreatorUserId == currentUserId,
                IsParticipant = isParticipant,
                CurrentParticipantsCount = activeParticipants.Count,
                IsFull = activeParticipants.Count >= meeting.ParticipantsCount,
                Interests = meeting.MeetingInterests?.Select(mi => new InterestDto
                {
                    Id = mi.Interest.Id,
                    Name = mi.Interest.Name,
                    Category = mi.Interest.Category,
                    IconUrl = mi.Interest.IconUrl
                }).ToList() ?? new List<InterestDto>(),
                Participants = activeParticipants.Select(p => new MeetingParticipantDto
                {
                    UserId = p.User?.Id ?? 0,
                    FirstName = p.User?.FirstName ?? "Unknown",
                    LastName = p.User?.LastName ?? "",
                    Picture = p.User?.Picture,
                    JoinedAt = p.JoinedAt
                }).ToList(),
                MyInvitationStatus = myInvitation?.Status
            };
        }
        catch (Exception ex)
        {
            // ✅ FIXED: Better error logging with context
            _logger.LogError(ex, "Error mapping meeting {MeetingId} to response for user {CurrentUserId}. " +
                                 "Creator null: {CreatorNull}, Participants count: {ParticipantsCount}, Interests count: {InterestsCount}",
                             meeting?.Id,
                             currentUserId,
                             meeting?.Creator == null,
                             meeting?.Participants?.Count,
                             meeting?.MeetingInterests?.Count);
            return null;
        }
    }

    [HttpPost("invitations/{invitationId}/ignore")]
    public async Task<IActionResult> IgnoreInvitation(long invitationId)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var invitation = await _context.MeetingInvitations
                .FirstOrDefaultAsync(i => i.Id == invitationId && i.InvitedUserId == currentUserId);

            if (invitation == null)
            {
                return NotFound("Invitation not found");
            }

            if (invitation.Status != "Pending")
            {
                return BadRequest("Invitation has already been responded to");
            }

            // Set status to Ignored (silent reject - no notification to creator)
            invitation.Status = "Ignored";
            invitation.RespondedAt = DateTime.UtcNow;

            await _context.SaveChangesAsync();

            _logger.LogInformation(
                "User {UserId} ignored invitation {InvitationId} for meeting {MeetingId}",
                currentUserId, invitationId, invitation.MeetingId
            );

            return Ok(new { message = "Uspešno ignorisan poziv." });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error ignoring invitation {InvitationId}", invitationId);
            return StatusCode(500, "An error occurred while ignoring the invitation");
        }
    }
}