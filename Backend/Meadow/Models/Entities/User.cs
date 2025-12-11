namespace Meadow.Models.Entities;

public partial class User
{
    public long Id { get; set; }
    public string? FirstName { get; set; }
    public string? LastName { get; set; }
    public string Email { get; set; }
    public string Password { get; set; }
    public bool Verified { get; set; } = false;
    public string? VerificationToken { get; set; }
    public DateTime? VerificationTokenExpires { get; set; }
    public string? Picture { get; set; }
    public string? City { get; set; }
    public string? StudyLevel { get; set; }
    public string? Gender { get; set; }
    public long? StudyProgramId { get; set; }
    public StudyProgram? StudyProgram { get; set; }
    public ICollection<UserInterest>? UserInterests { get; set; } = new List<UserInterest>();

    public string? RefreshToken { get; set; }
    public DateTime? RefreshTokenExpires { get; set; }
    public DateTime? RefreshTokenCreated { get; set; } 
}
