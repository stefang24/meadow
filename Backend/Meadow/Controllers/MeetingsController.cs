using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

[ApiController]
[Route("api/meetings")]
//[Authorize]
public class MeetingsController : ControllerBase
{
    private readonly MeadowDbContext _context;

    public MeetingsController(MeadowDbContext context)
    {
        _context = context;
    }

    private long GetCurrentUserId()
    {
        var userIdClaim = User.FindFirst(ClaimTypes.NameIdentifier);
        if (userIdClaim == null)
            throw new UnauthorizedAccessException("User not authenticated");
        return long.Parse(userIdClaim.Value);
    }

    [HttpPost]
    public async Task<IActionResult> Create([FromBody] CreateMeetingRequest request)
    {
        long creatorUserId = GetCurrentUserId();

        // Validacija za online link
        if (request.IsOnline && string.IsNullOrWhiteSpace(request.OnlineMeetingLink))
        {
            return BadRequest("Online meeting link is required for online meetings");
        }

        var meeting = new Meeting
        {
            Title = request.Title,
            ActivityTypeId = request.ActivityTypeId,
            MeetingType = request.MeetingType,
            PreferredGender = request.PreferredGender ?? 0,
            ParticipantsCount = request.ParticipantsCount,
            StartTime = request.StartTime.TimeOfDay,
            EndTime = request.EndTime.TimeOfDay,
            IsOnline = request.IsOnline,
            Location = request.IsOnline ? null : request.Location,
            OnlineMeetingLink = request.IsOnline ? request.OnlineMeetingLink : null,
            FacultyStudyProgramId = request.FacultyStudyProgramId,
            CreatorUserId = creatorUserId,
            CreatedAt = DateTime.UtcNow
        };

        foreach (var interestId in request.InterestIds)
        {
            meeting.MeetingInterests.Add(new MeetingInterest
            {
                InterestId = interestId
            });
        }

        // Kreator se automatski dodaje kao učesnik
        meeting.Participants.Add(new MeetingParticipant
        {
            UserId = creatorUserId,
            JoinedAt = DateTime.UtcNow,
            IsActive = true
        });

        _context.Meetings.Add(meeting);
        await _context.SaveChangesAsync();

        return Ok(new { meetingId = meeting.Id });
    }

    [HttpPut("{meetingId}")]
    public async Task<IActionResult> Update(long meetingId, [FromBody] UpdateMeetingRequest request)
    {
        long currentUserId = GetCurrentUserId();

        var meeting = await _context.Meetings
            .Include(m => m.MeetingInterests)
            .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

        if (meeting == null)
            return NotFound("Meeting not found");

        // Samo kreator može da edituje
        if (meeting.CreatorUserId != currentUserId)
            return Forbid();

        // Validacija za online link
        if (request.IsOnline && string.IsNullOrWhiteSpace(request.OnlineMeetingLink))
        {
            return BadRequest("Online meeting link is required for online meetings");
        }

        meeting.Title = request.Title;
        meeting.ActivityTypeId = request.ActivityTypeId;
        meeting.MeetingType = request.MeetingType;
        meeting.PreferredGender = request.PreferredGender ?? 0;
        meeting.ParticipantsCount = request.ParticipantsCount;
        meeting.StartTime = request.StartTime.TimeOfDay;
        meeting.EndTime = request.EndTime.TimeOfDay;
        meeting.IsOnline = request.IsOnline;
        meeting.Location = request.IsOnline ? null : request.Location;
        meeting.OnlineMeetingLink = request.IsOnline ? request.OnlineMeetingLink : null;
        meeting.FacultyStudyProgramId = request.FacultyStudyProgramId;

        // Ažuriraj interese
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

    [HttpPost("{meetingId}/join")]
    public async Task<IActionResult> JoinMeeting(long meetingId)
    {
        long currentUserId = GetCurrentUserId();

        var meeting = await _context.Meetings
            .Include(m => m.Participants)
            .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

        if (meeting == null)
            return NotFound("Meeting not found");

        // Proveri da li je već učesnik
        var existingParticipant = meeting.Participants
            .FirstOrDefault(p => p.UserId == currentUserId);

        if (existingParticipant != null && existingParticipant.IsActive)
            return BadRequest("You are already a participant");

        // Proveri da li je sastanak pun
        int activeParticipants = meeting.Participants.Count(p => p.IsActive);
        if (activeParticipants >= meeting.ParticipantsCount)
            return BadRequest("Meeting is full");

        // Ako je ranije napustio, reaktiviraj
        if (existingParticipant != null)
        {
            existingParticipant.IsActive = true;
            existingParticipant.JoinedAt = DateTime.UtcNow;
        }
        else
        {
            // Dodaj novog učesnika
            _context.MeetingParticipant.Add(new MeetingParticipant
            {
                MeetingId = meetingId,
                UserId = currentUserId,
                JoinedAt = DateTime.UtcNow,
                IsActive = true
            });
        }

        await _context.SaveChangesAsync();

        return Ok(new { message = "Successfully joined the meeting" });
    }

    [HttpPost("{meetingId}/leave")]
    public async Task<IActionResult> LeaveMeeting(long meetingId)
    {
        long currentUserId = GetCurrentUserId();

        var meeting = await _context.Meetings
            .Include(m => m.Participants)
            .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

        if (meeting == null)
            return NotFound("Meeting not found");

        // Kreator ne može da napusti sastanak
        if (meeting.CreatorUserId == currentUserId)
            return BadRequest("Creator cannot leave the meeting. Delete it instead.");

        var participant = meeting.Participants
            .FirstOrDefault(p => p.UserId == currentUserId && p.IsActive);

        if (participant == null)
            return BadRequest("You are not a participant of this meeting");

        participant.IsActive = false;
        await _context.SaveChangesAsync();

        return Ok(new { message = "Successfully left the meeting" });
    }

    [HttpGet("{meetingId}")]
    public async Task<IActionResult> GetMeeting(long meetingId)
    {
        long currentUserId = GetCurrentUserId();

        var meeting = await _context.Meetings
            .Include(m => m.Participants)
            .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

        if (meeting == null)
            return NotFound("Meeting not found");

        int activeParticipants = meeting.Participants.Count(p => p.IsActive);
        bool isParticipant = meeting.Participants.Any(p => p.UserId == currentUserId && p.IsActive);

        var response = new MeetingResponse
        {
            Id = meeting.Id,
            Title = meeting.Title,
            ActivityTypeId = meeting.ActivityTypeId,
            MeetingType = meeting.MeetingType,
            PreferredGender = meeting.PreferredGender,
            ParticipantsCount = meeting.ParticipantsCount,
            StartTime = meeting.StartTime,
            EndTime = meeting.EndTime,
            IsOnline = meeting.IsOnline,
            Location = meeting.Location,
            OnlineMeetingLink = meeting.OnlineMeetingLink,
            CreatorUserId = meeting.CreatorUserId,
            IsCreator = meeting.CreatorUserId == currentUserId,
            IsParticipant = isParticipant,
            CurrentParticipantsCount = activeParticipants,
            IsFull = activeParticipants >= meeting.ParticipantsCount,
            CreatedAt = meeting.CreatedAt
        };

        return Ok(response);
    }
    [HttpGet]
    public async Task<IActionResult> GetAllMeetings()
    {
        long currentUserId = GetCurrentUserId();

        var meetings = await _context.Meetings
            .Include(m => m.Participants)
            .Where(m => m.IsActive) 
            .OrderBy(m => m.StartTime) 
            .ToListAsync();

        var response = meetings.Select(meeting =>
        {
            int activeParticipantsCount = meeting.Participants.Count(p => p.IsActive);

            bool isParticipant = meeting.Participants.Any(p => p.UserId == currentUserId && p.IsActive);

            return new MeetingResponse
            {
                Id = meeting.Id,
                Title = meeting.Title,
                ActivityTypeId = meeting.ActivityTypeId,
                MeetingType = meeting.MeetingType,
                PreferredGender = meeting.PreferredGender,
                ParticipantsCount = meeting.ParticipantsCount,
                StartTime = meeting.StartTime,
                EndTime = meeting.EndTime,
                IsOnline = meeting.IsOnline,
                Location = meeting.Location,
                OnlineMeetingLink = meeting.OnlineMeetingLink,
                CreatorUserId = meeting.CreatorUserId,
                IsCreator = meeting.CreatorUserId == currentUserId,
                IsParticipant = isParticipant,
                CurrentParticipantsCount = activeParticipantsCount,
                IsFull = activeParticipantsCount >= meeting.ParticipantsCount,
                CreatedAt = meeting.CreatedAt
            };
        });

        return Ok(response);
    }

    [HttpDelete("{meetingId}")]
    public async Task<IActionResult> DeleteMeeting(long meetingId)
    {
        long currentUserId = GetCurrentUserId();

        var meeting = await _context.Meetings
            .FirstOrDefaultAsync(m => m.Id == meetingId && m.IsActive);

        if (meeting == null)
            return NotFound("Meeting not found");

        // Samo kreator može da obriše
        if (meeting.CreatorUserId != currentUserId)
            return Forbid();

        meeting.IsActive = false;
        await _context.SaveChangesAsync();

        return Ok(new { message = "Meeting deleted successfully" });
    }
}