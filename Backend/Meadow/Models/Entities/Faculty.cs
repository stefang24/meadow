namespace Meadow.Models.Entities
{
    public class Faculty
    {
        public long Id { get; set; }
        public string Name { get; set; }
        public string City { get; set; }
        public long UniversityId { get; set; }
        public University University { get; set; }
        public ICollection<FacultyStudyProgram> FacultyStudyPrograms { get; set; } = new List<FacultyStudyProgram>();
    }
}