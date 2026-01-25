namespace Meadow.Models.DTOs
{
    public class MatchedUserDto
    {
        public long UserId { get; set; }
        public string FirstName { get; set; }
        public string LastName { get; set; }
        public string? Picture { get; set; }
        public string? City { get; set; }
        public string? Gender { get; set; }
        public List<InterestDto> CommonInterests { get; set; } = new List<InterestDto>();
        public int CommonInterestCount { get; set; }
        public bool IsAlreadyInvited { get; set; }
    }
}
