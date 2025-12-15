using MapsterMapper;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Services
{
    public class FacultyService
    {
        private readonly FacultyRepository _repository;
        private readonly IMapper _mapper;

        public FacultyService(FacultyRepository repository, IMapper mapper)
        {
            _repository = repository;
            _mapper = mapper;
        }
        public async Task<List<Faculty>> GetAllFacultiesAsync()
        {
            return await _repository.GetAllFacultiesAsync();
        }

        public async Task<List<FacultyStudyProgram>> GetFacultyStudyProgramsAsync()
        {
            return await _repository.GetFacultyStudyProgramsAsync();
        }
        public async Task<List<FacultyResponseDto>> GetFacultiesByUniversityIdAsync(long universityId)
        {
            var faculties = await _repository.GetFacultiesByUniversityIdAsync(universityId);

            return _mapper.Map<List<FacultyResponseDto>>(faculties);
        }
    }
}