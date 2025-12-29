using Meadow.Models.Entities;
using System.Numerics;

namespace Meadow.Models.DTOs
{
    public class UserAcademicDetailsRequestDto
    {
        public string FirstName { get; set; }
        public string LastName { get; set; }

        public string City { get; set; }
        public string Gender { get; set; }
        public string StudyLevel { get; set; }

        public long UniversityId { get; set; }
        public long FacultyId { get; set; }
        public long ProgramId { get; set; }

        public IFormFile? Image { get; set; }
    }
}