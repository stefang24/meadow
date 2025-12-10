namespace Meadow.Models.DTOs
{
    /// <summary>
    /// DTO za prijem kriterijuma pretrage i paginacije za Interesovanja (Typeahead funkcionalnost).
    /// </summary>
    public class InterestSearchRequestDto
    {
        /// <summary>
        /// Opcionalni pojam za tekstualnu pretragu po Nazivu ili Kategoriji Interesovanja.
        /// </summary>
        public string? SearchTerm { get; set; }

        public int PageNumber { get; set; } = 1;
        public int PageSize { get; set; } = 500;
    }
}
