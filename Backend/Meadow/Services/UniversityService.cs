using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UniversityService
    {
        private readonly UniversityRepository _repository;

        public UniversityService(UniversityRepository repository)
        {
            _repository = repository;
        }
        public async Task<List<University>> GetAllUniversitiesAsync()
        {
            return await _repository.GetAllUniversitiesAsync();
        }
    }
}