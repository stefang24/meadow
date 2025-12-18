using Meadow.Models.Entities;

namespace Meadow.Repositories
{
    public interface IFacultyRepository : IRepository<Faculty>
    {
        public Task<List<FacultyStudyProgram>> GetFacultyStudyProgramsAsync();

        public Task<List<Faculty>> GetFacultiesByUniversityIdAsync(long universityId);
    }
}
