namespace Meadow.Models.Entities;

public class User
{
    public long Id { get; set; }
    public string? FirstName { get; set; }
    public string? LastName { get; set; }
    public string Email { get; set; }
    public string Password { get; set; }
    public bool Verified { get; set; } = false;
    public string? Picture { get; set; }
    public string? City { get; set; }
    public string? StudyLevel { get; set; }
    public string? Gender { get; set; }
    public long? FacultyStudyProgramId { get; set; }
    public FacultyStudyProgram? FacultyStudyProgram { get; set; }
    public ICollection<UserInterest>? UserInterests { get; set; } = new List<UserInterest>();
    public string? VerificationToken { get; set; }
    public DateTime? VerificationTokenExpires { get; set; }
    public string? RefreshToken { get; set; }
    public DateTime? RefreshTokenExpires { get; set; }
    public DateTime? RefreshTokenCreated { get; set; }
    public DateTime? LastSeenAt { get; set; }
    public bool? IsOnline { get; set; }
    public ICollection<ChatParticipant> ChatParticipants { get; set; }
    public ICollection<Message> Messages { get; set; }
    public ICollection<UserConnection> Connections { get; set; }
    public string? PasswordResetToken { get; set; }
    public DateTime? PasswordResetTokenExpires { get; set; }

    public string Role { get; set; } = "User";
    public bool IsBanned { get; set; } = false;
    public DateTime? BannedAt { get; set; }
    public int ReportCount { get; set; } = 0;

    // Navigation properties
    public virtual ICollection<UserBlock> BlockedUsers { get; set; }
    public virtual ICollection<UserBlock> BlockedByUsers { get; set; }
    public virtual ICollection<UserReport> ReportsMade { get; set; }
    public virtual ICollection<UserReport> ReportsReceived { get; set; }
    public virtual ICollection<UserBan> Bans { get; set; }
    public virtual ICollection<UnbanRequest> UnbanRequests { get; set; }
    public double? Latitude { get; set; }
    public double? Longitude { get; set; }
    public DateTime? LastLocationUpdate { get; set; }
    public double? OffsetLatitude { get; set; }
    public double? OffsetLongitude { get; set; }
}
