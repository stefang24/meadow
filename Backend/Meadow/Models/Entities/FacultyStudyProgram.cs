namespace Meadow.Models.Entities
{
    public class FacultyStudyProgram
    {
        public long Id { get; set; }
        public long FacultyId { get; set; }
        public long StudyProgramId { get; set; }
        public Faculty Faculty { get; set; }
        public StudyProgram StudyProgram { get; set; }
        public ICollection<User> EnrolledUsers { get; set; } = new List<User>();
    }
}