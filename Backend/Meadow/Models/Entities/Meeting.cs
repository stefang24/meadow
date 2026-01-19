namespace Meadow.Models.Entities;

public class Meeting
{
    public long Id { get; set; }
    public string Title { get; set; }
    public int ActivityTypeId { get; set; }
    public ActivityType ActivityType { get; set; }
    public int MeetingType { get; set; }
    public int PreferredGender { get; set; }
    public int ParticipantsCount { get; set; }
    public TimeSpan StartTime { get; set; }
    public TimeSpan EndTime { get; set; }
    public bool IsOnline { get; set; }
    public string? Location { get; set; }

    public string? OnlineMeetingLink { get; set; }

    public long CreatorUserId { get; set; }
    public User Creator { get; set; }
    public long? FacultyStudyProgramId { get; set; }
    public FacultyStudyProgram? FacultyStudyProgram { get; set; }
    public DateTime CreatedAt { get; set; }
    public bool IsActive { get; set; } = true;

    public ICollection<MeetingInterest> MeetingInterests { get; set; } = new List<MeetingInterest>();

    public ICollection<MeetingParticipant> Participants { get; set; } = new List<MeetingParticipant>();
}