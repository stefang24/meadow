using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using System.Security.Claims;

[ApiController]
[Route("api/meetings")]
[Authorize]
public class MeetingsController : ControllerBase
{
    private readonly MeadowDbContext _context;

    public MeetingsController(MeadowDbContext context)
    {
        _context = context;
    }

    [HttpPost]
    public async Task<IActionResult> Create([FromBody] CreateMeetingRequest request)
    {
        var userIdClaim = User.FindFirst(ClaimTypes.NameIdentifier);

        if (userIdClaim == null)
            return Unauthorized("User not authenticated");

        long creatorUserId = long.Parse(userIdClaim.Value);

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

        _context.Meetings.Add(meeting);
        await _context.SaveChangesAsync();

        return Ok(new { meetingId = meeting.Id });
    }
}
