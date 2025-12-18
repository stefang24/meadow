namespace Meadow.Models.DTOs
{
    public class UpdateInterestDto
    {
        public long UserId { get; set; }
        public List<long> Interests { get; set; } = new List<long>();
    }
}