using Meadow.Context;
using Meadow.Models.DTOs;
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

        public async Task<(List<Interest> Interests, int TotalCount)> SearchInterestsAsync(InterestSearchRequestDto request)
        {
            var interestsQuery = _context.Interests.AsQueryable();

            if (!string.IsNullOrWhiteSpace(request.SearchTerm))
            {
                string search = request.SearchTerm.Trim().ToLower();

                interestsQuery = interestsQuery.Where(i =>
                    i.Name.ToLower().Contains(search) ||
                    i.Category.ToLower().Contains(search)
                );
            }

            int totalCount = await interestsQuery.CountAsync();

            interestsQuery = interestsQuery
                .OrderBy(i => i.Category)
                .ThenBy(i => i.Name)
                .Skip((request.PageNumber - 1) * request.PageSize)
                .Take(request.PageSize);

            var interests = await interestsQuery.ToListAsync();

            return (interests, totalCount);
        }
    }
}
