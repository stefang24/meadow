namespace Meadow.Models.Entities;

public class Meeting
{
    public long Id { get; set; }
    public string Title { get; set; }

    // Meeting visibility: "Public" or "Private"
    public string MeetingVisibility { get; set; }

    // Meeting format: 0 = OneOnOne, 1 = Group
    public int MeetingFormat { get; set; }

    // Gender preference: 0 = Any, 1 = Male, 2 = Female
    public int? PreferredGender { get; set; }

    // Participant limits
    public int ParticipantsCount { get; set; }

    // Date and time
    public DateTime MeetingDate { get; set; }
    public TimeSpan StartTime { get; set; }
    public TimeSpan EndTime { get; set; }

    // Location details
    public bool IsOnline { get; set; }
    public string? Location { get; set; }
    public string? OnlineMeetingLink { get; set; }

    // Creator and faculty program
    public long CreatorUserId { get; set; }
    public User Creator { get; set; }

    public long? FacultyStudyProgramId { get; set; }
    public FacultyStudyProgram? FacultyStudyProgram { get; set; }

    // Chat associated with this meeting
    public long? ChatId { get; set; }
    public Chat? Chat { get; set; }

    // Metadata
    public DateTime CreatedAt { get; set; }
    public bool IsActive { get; set; } = true;

    // Navigation properties
    public ICollection<MeetingInterest> MeetingInterests { get; set; } = new List<MeetingInterest>();
    public ICollection<MeetingParticipant> Participants { get; set; } = new List<MeetingParticipant>();
    public ICollection<MeetingInvitation> Invitations { get; set; } = new List<MeetingInvitation>();
}