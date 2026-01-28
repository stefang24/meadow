namespace Meadow.Models.DTOs
{
    /// <summary>
    /// DTO za prijem kriterijuma pretrage korisnika sa mobilne aplikacije.
    /// Sadrži sve filtere i parametre za paginaciju.
    /// </summary>
    public class UserSearchRequestDto
    {
        public string? SearchTerm { get; set; }

        public List<string>? Cities { get; set; }
        public List<string>? Genders { get; set; }
        public List<string>? StudyLevels { get; set; }

        public List<long>? UniversityIds { get; set; }
        public List<string>? FacultyNames { get; set; }
        public List<string>? InterestNames { get; set; }
        public List<string>? ActivityTypes { get; set; }

        public int PageNumber { get; set; } = 1;
        public int PageSize { get; set; } = 20;
    }
}