using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    public class StudyProgram
    {
        public long Id { get; set; }
        public string Name { get; set; }
        public ICollection<FacultyStudyProgram> FacultyStudyPrograms { get; set; } = new List<FacultyStudyProgram>();
    }
}