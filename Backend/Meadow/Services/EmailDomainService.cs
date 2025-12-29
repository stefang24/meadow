using Meadow.Context;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Services
{
    public class EmailDomainService
    {
        private readonly MeadowDbContext _context;

        public EmailDomainService(MeadowDbContext context)
        {
            _context = context;
        }

        public async Task<bool> isAllowedDomain(string email)
        {
            var domain = email.Split('@').Last();

            var allowedDomains = await _context.AllowedEmailDomains
                .Select(d => d.Domain)
                .ToListAsync();

            return allowedDomains.Any(allowedDomain => domain.EndsWith(allowedDomain));
        }
    }
}