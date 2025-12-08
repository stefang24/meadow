using Meadow.Context;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Repositories
{
    public class InterestRepository : IInterestRepository
    {
        private readonly MeadowDbContext _context;

        public InterestRepository(MeadowDbContext context)
        {
            _context = context;
        }

        public async Task<List<Interest>> GetAllAsync()
        {
            return await _context.Interests.ToListAsync();
        }
    }
}
