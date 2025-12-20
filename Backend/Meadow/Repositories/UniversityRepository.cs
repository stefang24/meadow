using Meadow.Context;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Repositories
{
    public class UniversityRepository : IUniversityRepository
    {
        private readonly MeadowDbContext _context;

        public UniversityRepository(MeadowDbContext context)
        {
            _context = context;
        }

        public async Task<List<University>> GetAllAsync()
        {
            return await _context.Universities.ToListAsync();
        }
    }
}
