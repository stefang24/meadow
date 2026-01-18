namespace Meadow.Models.DTOs
{
    public class RecommendationFiltersDto
    {
        public string? City { get; set; }
        public string? Faculty { get; set; }
        public string? Gender { get; set; }
        public string? StudyLevel { get; set; }
        public int? MinStudyYear { get; set; }
        public int? MaxStudyYear { get; set; }
    }
}
