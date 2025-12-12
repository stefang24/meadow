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

            return await _context.AllowedEmailDomains.AnyAsync(d => d.Domain == domain);

        }

    }

}