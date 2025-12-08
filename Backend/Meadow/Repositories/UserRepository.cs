using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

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
            return await _context.Users
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                        .ThenInclude(f => f.University)
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram)
                .Include(u => u.UserInterests)
                    .ThenInclude(ui => ui.Interest)
                .FirstOrDefaultAsync(u => u.Id == id);
        }

        public async Task<String> UpdateProfileAsync(UserProfileDto dto)
        {
            var user = await _context.Users.FindAsync(dto.Id);
            user.FirstName = dto.FirstName;
            user.LastName = dto.LastName;
            user.StudyLevel = dto.StudyLevel;
            user.City = dto.City;
            user.Gender = dto.Gender;
            user.FacultyStudyProgramId = dto.FacultyStudyProgramId;

            await _context.SaveChangesAsync();

            return "Profil je ažuriran";
        }
        public async Task<User?> GetOnlyUserByIdAsync(long userId)
        {
            return await _context.Users.FindAsync(userId);
        } 

        public async Task SaveChangesAsync()
        {
            await _context.SaveChangesAsync();
            return;
        }

        public async Task<List<Interest>> GetAllInterestsAsync()
        {
            return await _context.Interests.ToListAsync();
        }

        public async Task<string> UpdateInterestsAsync(UpdateInterestDto dto)
        {
            var existingInterests = await _context.UserInterests
                .Where(u => u.UserId == dto.UserId)
                .ToListAsync();

            _context.UserInterests.RemoveRange(existingInterests);

            await _context.SaveChangesAsync();

            foreach (var item in dto.Interests)
            {
                await _context.UserInterests.AddAsync(new UserInterest { InterestId = item, UserId = dto.UserId });
            }
            await _context.SaveChangesAsync();

            return "Azurirana interesovanja";
        }
    }
}