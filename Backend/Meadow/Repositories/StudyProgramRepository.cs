using Meadow.Context;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Repositories
{
    public class StudyProgramRepository
    {
        private readonly MeadowDbContext _context;

        public StudyProgramRepository(MeadowDbContext context)
        {
            _context = context;
        }
        public async Task<List<StudyProgram>> GetAllProgramsAsync()
        {
            return await _context.StudyPrograms.ToListAsync();
        }
    }
}
