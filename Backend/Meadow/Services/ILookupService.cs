using Meadow.Models.DTOs;

namespace Meadow.Services
{
    public interface ILookupService
    {
        Task<List<LookupDto>> GetUniversitiesAsync();
        Task<List<LookupDto>> GetFacultiesAsync();
        Task<List<InterestLookupDto>> GetInterestsAsync();
        Task<List<string>> GetCitiesAsync();
        List<string> GetStudyLevels();
        List<string> GetGenders();
    }
}
