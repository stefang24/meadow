namespace Meadow.Models.DTOs
{
    public class UserProfileDto
    {
        public long Id { get; set; }
        public string FirstName { get; set; }
        public string LastName { get; set; }
        public string Email { get; set; }
        public bool Verified { get; set; } = false;
        public string Picture { get; set; }
        public string City { get; set; }
        public string StudyLevel { get; set; }
        public string Gender { get; set; }
        public string ProgramName { get; set; }
        public string FacultyName { get; set; }
        public string UniversityName { get; set; }
        public List<long> UserInterests { get; set; } = new List<long>();
        public long FacultyStudyProgramId { get; set; }
        public string Role { get; set; } = "User";
    }
}