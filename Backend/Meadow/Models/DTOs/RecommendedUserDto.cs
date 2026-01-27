namespace Meadow.Models.DTOs
{
    public class RecommendedUserDto
    {
        public long Id { get; set; }
        public string FirstName { get; set; } = string.Empty;
        public string LastName { get; set; } = string.Empty;
        public string City { get; set; } = string.Empty;
        public string Gender { get; set; } = string.Empty;
        public string StudyLevel { get; set; } = string.Empty;
        public string StudyProgramName { get; set; } = string.Empty;
        public string FacultyName { get; set; } = string.Empty;
        public string UniversityName { get; set; } = string.Empty;
        public string Picture { get; set; } = string.Empty;
        public List<RecommendedUserInterestDto> Interests { get; set; } = new();
        public double SimilarityScore { get; set; }
        public double FinalScore { get; set; }
        public List<string> MatchReasons { get; set; } = new();
    }
}
