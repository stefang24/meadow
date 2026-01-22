namespace Meadow.Models.DTOs
{
    public class RecommendUsersResponseDto
    {
        public long UserId { get; set; }
        public List<RecommendedUserDto> Recommendations { get; set; } = new();
        public int TotalFound { get; set; }
    }
}
