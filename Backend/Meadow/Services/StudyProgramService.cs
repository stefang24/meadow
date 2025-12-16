using MapsterMapper;
using Meadow.Models.Entities;
using Meadow.Repositories;
using Meadow.Models.DTOs;
namespace Meadow.Services
{
    public class StudyProgramService
    {
        private readonly StudyProgramRepository _repository;
        private readonly IMapper _mapper;
        public StudyProgramService(StudyProgramRepository repository, IMapper mapper)
        {
            _mapper = mapper;
            _repository = repository;
        }
        public async Task<List<StudyProgram>> GetAllProgramsAsync()
        {
            return await _repository.GetAllProgramsAsync();
        }
        public async Task<List<StudyProgramResponseDto>> GetStudyProgramsByFacultyIdAsync(long facultyId)
        {
            var programs = await _repository.GetStudyProgramsByFacultyIdAsync(facultyId);

            return _mapper.Map<List<StudyProgramResponseDto>>(programs);
        }
    }
}