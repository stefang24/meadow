using Meadow.Models.Entities;
using Meadow.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Services
{
    public class FacultyService
    {
        private readonly FacultyRepository _repository;

        public FacultyService(FacultyRepository repository)
        {
            _repository = repository;
        }
        public async Task<List<Faculty>> GetAllFacultiesAsync()
        {
            return await _repository.GetAllFacultiesAsync();
        }

        public async Task<List<FacultyStudyProgram>> GetFacultyStudyProgramsAsync()
        {
            return await _repository.GetFacultyStudyProgramsAsync();
        }
    }
}