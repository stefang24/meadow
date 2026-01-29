using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UniversityService
    {
        private readonly IUniversityRepository _repository;

        public UniversityService(IUniversityRepository repository)
        {
            _repository = repository;
        }
        public async Task<List<University>> GetAllUniversitiesAsync()
        {
            return await _repository.GetAllAsync();
        }
    }
}