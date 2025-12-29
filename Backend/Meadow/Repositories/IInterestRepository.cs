using Meadow.Models.DTOs;
using Meadow.Models.Entities;

namespace Meadow.Repositories
{
    public interface IInterestRepository : IRepository<Interest>
    {
        Task<(List<Interest> Interests, int TotalCount)> SearchInterestsAsync(InterestSearchRequestDto searchDto);
    }
}
