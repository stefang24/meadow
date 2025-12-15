namespace Meadow.Models.DTOs
{
    public class UserSearchResponseDto
    {
        public long Id { get; set; }
        public string FirstName { get; set; }
        public string LastName { get; set; }
        public string Picture { get; set; }
        public string City { get; set; }
        public string Gender { get; set; }
        public string StudyLevel { get; set; }

        public string StudyProgramName { get; set; }
        public string FacultyName { get; set; }
        public string UniversityName { get; set; }

        public List<InterestLookupDto> Interests { get; set; } = new List<InterestLookupDto>();
    }
}
