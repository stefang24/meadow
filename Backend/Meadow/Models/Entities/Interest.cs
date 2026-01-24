namespace Meadow.Models.Entities
{
    public class Interest
    {
        public long Id { get; set; }
        public string Name { get; set; }
        public string Category { get; set; }
        public string? IconUrl { get; set; } // New field for icon URLs
        public ICollection<UserInterest> UserInterests { get; set; } = new List<UserInterest>();
        public ICollection<MeetingInterest> MeetingInterests { get; set; } = new List<MeetingInterest>();
    }
}