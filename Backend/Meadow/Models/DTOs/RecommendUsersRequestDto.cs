namespace Meadow.Models.DTOs
{
    public class RecommendUsersRequestDto
    {
        public long UserId { get; set; }
        public RecommendationFiltersDto? Filters { get; set; }
        public int Limit { get; set; } = 20;
    }
}
