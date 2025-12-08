using Meadow.Context;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Repositories
{
    public class UniversityRepository
    {
        private readonly MeadowDbContext _context;

        public UniversityRepository(MeadowDbContext context)
        {
            _context = context;
        }
        public async Task<List<University>> GetAllUniversitiesAsync()
        {
            return await _context.Universities.ToListAsync();
        }
    }
}