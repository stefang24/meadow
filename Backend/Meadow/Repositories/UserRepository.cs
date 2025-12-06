using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;
using System.Numerics;

namespace Meadow.Repositories
{
    public class UserRepository
    {
        private readonly MeadowDbContext _context;

        public UserRepository(MeadowDbContext context)
        {
            _context = context;
        }

        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _context.Users.ToListAsync();
        }

        public async Task<User?> GetUserByIdAsync(long id)
        {
            return await _context.Users.FindAsync(id);
        }
        public async Task<User?> GetByEmailAndPasswordAsync(string email, string password)
        {
            return await _context.Users
                .FirstOrDefaultAsync(u => u.Email == email && u.Password == password);
            //hashiranje 
        }


        public async Task<User?> InsertUserAsync(User user)
        {
            await _context.Users.AddAsync(user);
            int result = await _context.SaveChangesAsync();
            if (result == 0) {
                return null;
            }
            return user;
        }
        //public async Task<bool> EmailExistsAsync(string email)
        //{
        //    return await _context.Users.AnyAsync(x => x.Email == email);
        //}
    }
}