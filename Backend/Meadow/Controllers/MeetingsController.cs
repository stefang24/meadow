using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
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
    private readonly ILogger<MeetingsController> _logger;

    public MeetingsController(
        MeadowDbContext context,
        MeetingService meetingService,
        ILogger<MeetingsController> logger)
    {
        _context = context;
        _meetingService = meetingService;
        _logger = logger;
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
                    .ThenInclude(p => p.User) // ✅ DODATO: Učitaj User podatke
                .Include(m => m.Invitations)  // ✅ DODATO: Učitaj Invitations
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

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
                    .ThenInclude(p => p.User) // ✅ DODATO: Učitaj User podatke
                .Include(m => m.Invitations)  // ✅ DODATO: Učitaj Invitations
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                .Include(m => m.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .OrderBy(m => m.MeetingDate)
                .ThenBy(m => m.StartTime)
                .ToListAsync();

            var response = meetings.Select(m => MapToMeetingResponse(m, currentUserId)).ToList();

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
                       m.Participants.Any(p => p.UserId == currentUserId && p.IsActive))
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

            var response = meetings.Select(m => MapToMeetingResponse(m, currentUserId)).ToList();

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

            // Update meeting
            meeting.Title = request.Title;
            meeting.PreferredGender = request.PreferredGender;
            meeting.MeetingDate = meetingDate; // ✅ Now UTC
            meeting.StartTime = startTime;
            meeting.EndTime = endTime;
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
    /// </summary>
    [HttpPost("{meetingId}/join")]
    public async Task<IActionResult> JoinMeeting(long meetingId)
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

            if (meeting.MeetingVisibility != "Public")
                return BadRequest("Cannot join private meetings directly");

            // Check if already a participant
            var existingParticipant = meeting.Participants
                .FirstOrDefault(p => p.UserId == currentUserId);

            if (existingParticipant != null && existingParticipant.IsActive)
                return BadRequest("You are already a participant");

            // Check if meeting is full
            var activeParticipantsCount = meeting.Participants.Count(p => p.IsActive);
            if (activeParticipantsCount >= meeting.ParticipantsCount)
                return BadRequest("Meeting is full");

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

            // Add to chat if exists
            if (meeting.ChatId.HasValue)
            {
                await _meetingService.AddUserToMeetingChat(meeting.ChatId.Value, currentUserId);
            }

            return Ok(new { message = "Successfully joined the meeting" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error joining meeting");
            return StatusCode(500, "Error joining meeting");
        }
    }

    /// <summary>
    /// Leave a meeting
    /// POST /api/meetings/{meetingId}/leave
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

            participant.IsActive = false;
            await _context.SaveChangesAsync();

            // Remove from chat if exists
            if (meeting.ChatId.HasValue)
            {
                await _meetingService.RemoveUserFromMeetingChat(meeting.ChatId.Value, currentUserId);
            }

            return Ok(new { message = "Successfully left the meeting" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error leaving meeting");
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
    /// Invite users to a private meeting
    /// POST /api/meetings/{meetingId}/invite
    /// </summary>
    [HttpPost("{meetingId}/invite")]
    public async Task<IActionResult> InviteUsers(long meetingId, [FromBody] InviteUsersRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var meeting = await _context.Meetings
                .Include(m => m.Invitations)
                .Include(m => m.Participants)
                .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

            if (meeting == null)
                return NotFound("Meeting not found");

            if (meeting.CreatorUserId != currentUserId)
                return Forbid();

            // Check if meeting is full
            var activeParticipantsCount = meeting.Participants.Count(p => p.IsActive);
            var availableSlots = meeting.ParticipantsCount - activeParticipantsCount;

            if (request.UserIds.Count > availableSlots)
                return BadRequest($"Cannot invite {request.UserIds.Count} users. Only {availableSlots} slots available.");

            // Filter out already invited users
            var alreadyInvitedUserIds = meeting.Invitations.Select(i => i.InvitedUserId).ToList();
            var newInvites = request.UserIds.Where(id => !alreadyInvitedUserIds.Contains(id)).ToList();

            if (!newInvites.Any())
                return BadRequest("All selected users have already been invited");

            // Create invitations
            var invitations = newInvites.Select(userId => new MeetingInvitation
            {
                MeetingId = meetingId,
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
                newInvites,
                $"{creator.FirstName} {creator.LastName}"
            );

            return Ok(new { message = $"Successfully invited {newInvites.Count} users" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error inviting users");
            return StatusCode(500, "Error inviting users");
        }
    }

    /// <summary>
    /// Get my meeting invitations
    /// GET /api/meetings/invitations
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
                    Status = i.Status
                })
                .ToListAsync();

            return Ok(invitations);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error getting invitations");
            return StatusCode(500, "Error fetching invitations");
        }
    }

    /// <summary>
    /// Respond to a meeting invitation
    /// POST /api/meetings/invitations/{invitationId}/respond
    /// </summary>
    [HttpPost("invitations/{invitationId}/respond")]
    public async Task<IActionResult> RespondToInvitation(long invitationId, [FromBody] RespondToInvitationRequest request)
    {
        var currentUserId = GetCurrentUserId();
        if (currentUserId == 0) return Unauthorized();

        try
        {
            var invitation = await _context.MeetingInvitations
                .Include(i => i.Meeting)
                    .ThenInclude(m => m.Participants)
                .FirstOrDefaultAsync(i => i.Id == invitationId && i.InvitedUserId == currentUserId);

            if (invitation == null)
                return NotFound("Invitation not found");

            if (invitation.Status != "Pending")
                return BadRequest("Invitation has already been responded to");

            if (request.Response != "Accepted" && request.Response != "Declined")
                return BadRequest("Invalid response");

            // Update invitation status
            invitation.Status = request.Response;
            invitation.RespondedAt = DateTime.UtcNow;

            if (request.Response == "Accepted")
            {
                // Check if meeting is full
                var activeParticipantsCount = invitation.Meeting.Participants.Count(p => p.IsActive);
                if (activeParticipantsCount >= invitation.Meeting.ParticipantsCount)
                {
                    invitation.Status = "Declined";
                    await _context.SaveChangesAsync();
                    return BadRequest("Meeting is now full");
                }

                // Add as participant
                _context.MeetingParticipants.Add(new MeetingParticipant
                {
                    MeetingId = invitation.MeetingId,
                    UserId = currentUserId,
                    JoinedAt = DateTime.UtcNow,
                    IsActive = true
                });

                await _context.SaveChangesAsync();

                // Handle chat creation/addition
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
            }
            else
            {
                await _context.SaveChangesAsync();
            }

            return Ok(new { message = $"Invitation {request.Response.ToLower()}" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error responding to invitation");
            return StatusCode(500, "Error responding to invitation");
        }
    }

    // Helper method to map Meeting entity to MeetingResponse DTO
    private MeetingResponse MapToMeetingResponse(Meeting meeting, long currentUserId)
    {
        var activeParticipants = meeting.Participants.Where(p => p.IsActive).ToList();
        var isParticipant = activeParticipants.Any(p => p.UserId == currentUserId);
        var myInvitation = meeting.Invitations?.FirstOrDefault(i => i.InvitedUserId == currentUserId);

        try
        {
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
                Interests = meeting.MeetingInterests.Select(mi => new InterestDto
                {
                    Id = mi.Interest.Id,
                    Name = mi.Interest.Name,
                    Category = mi.Interest.Category,
                    IconUrl = mi.Interest.IconUrl
                }).ToList(),
                Participants = activeParticipants.Select(p => new MeetingParticipantDto
                {
                    UserId = p.User.Id,
                    FirstName = p.User.FirstName,
                    LastName = p.User.LastName,
                    Picture = p.User.Picture,
                    JoinedAt = p.JoinedAt
                }).ToList(),
                MyInvitationStatus = myInvitation?.Status
            };
        }
        catch (Exception ex)
        {
            Console.WriteLine(ex.StackTrace);
            Console.WriteLine("KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK");
            return new MeetingResponse();
        }
        
    }
}