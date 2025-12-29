namespace Meadow.Models.DTOs
{
    /// <summary>
    /// Generički DTO za stavke u padajućim listama (Univerzitet, Fakultet, Grad, itd.).
    /// </summary>
    public class LookupDto
    {
        public long Id { get; set; }
        public string Name { get; set; }
    }

    /// <summary>
    /// Prošireni DTO, koristan za Interesovanja jer uključuje i kategoriju.
    /// </summary>
    public class InterestLookupDto : LookupDto
    {
        public string Category { get; set; }
    }

}
