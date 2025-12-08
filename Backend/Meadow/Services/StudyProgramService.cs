using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class StudyProgramService
    {
        private readonly StudyProgramRepository _repository;

        public StudyProgramService(StudyProgramRepository repository)
        {
            _repository = repository;
        }
        public async Task<List<StudyProgram>> GetAllProgramsAsync()
        {
            return await _repository.GetAllProgramsAsync();
        }
    }
}