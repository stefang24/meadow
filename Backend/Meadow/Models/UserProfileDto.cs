namespace Meadow.Models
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
        public ICollection<UserInterest> UserInterests { get; set; } = new List<UserInterest>();
        public long FacultyStudyProgramId { get; set; }
    }
}