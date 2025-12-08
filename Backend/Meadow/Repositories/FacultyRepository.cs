using Meadow.Context;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Repositories
{
    public class FacultyRepository : IFacultyRepository
    {
        private readonly MeadowDbContext _context;

        public FacultyRepository(MeadowDbContext context)
        {
            _context = context;
        }

        public async Task<List<Faculty>> GetAllAsync()
        {
            return await _context.Faculties.ToListAsync();
        }
    }
}
