namespace Meadow.Models.Entities
{
    public class Interest
    {
        public long Id { get; set; }
        public string Name { get; set; }
        public string Category { get; set; }
        public ICollection<UserInterest> UserInterests { get; set; } = new List<UserInterest>();
    }
}
