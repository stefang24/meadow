namespace Meadow.Models.DTOs
{
    /// <summary>
    /// Generički DTO za standardizovani paginirani odgovor. 
    /// Omotava listu rezultata i dodaje metapodatke paginacije.
    /// </summary>
    /// <typeparam name="T">Tip entiteta koji se vraća (npr. UserSearchResponseDto).</typeparam>
    public class PaginationResponse<T>
    {
        public IEnumerable<T> Items { get; set; }
        public int CurrentPage { get; set; }
        public int PageSize { get; set; }
        public int TotalCount { get; set; }
        public int TotalPages => (int)Math.Ceiling((double)TotalCount / PageSize);

        public PaginationResponse(IEnumerable<T> items, int count, int pageNumber, int pageSize)
        {
            Items = items;
            TotalCount = count;
            PageSize = pageSize;
            CurrentPage = pageNumber;
        }
    }
}
