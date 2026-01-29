namespace Meadow.Models.Entities
{
    public class University
    {
        public long Id { get; set; }
        public string Name { get; set; }
        public string City { get; set; }
        public ICollection<Faculty> Faculties { get; set; } = new List<Faculty>();
    }
}
