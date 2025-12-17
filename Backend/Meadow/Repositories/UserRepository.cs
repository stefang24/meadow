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
            return await _context.Users.FindAsync(id);
        }

        /// <summary>
        /// Filtrira korisnike dinamički na osnovu kriterijuma.
        /// Vraća Tuple: Item1 = Listu paginiranih korisnika, Item2 = Ukupan broj rezultata.
        /// </summary>
        public async Task<Tuple<List<User>, int>> SearchUsersAsync(UserSearchRequestDto searchDto)
        {
            IQueryable<User> query = _context.Users
                .Include(u => u.UserInterests)
                    .ThenInclude(ui => ui.Interest)
                .Include(u => u.StudyProgram)
                    .ThenInclude(sp => sp.FacultyStudyPrograms)
                        .ThenInclude(fsp => fsp.Faculty)
                            .ThenInclude(f => f.University);

            if (searchDto.Cities != null && searchDto.Cities.Any())
            {
                query = query.Where(u => searchDto.Cities.Contains(u.City));
            }

            if (searchDto.Genders != null && searchDto.Genders.Any())
            {
                query = query.Where(u => searchDto.Genders.Contains(u.Gender));
            }

            if (searchDto.StudyLevels != null && searchDto.StudyLevels.Any())
            {
                query = query.Where(u => searchDto.StudyLevels.Contains(u.StudyLevel));
            }

            // IMPROVED: Combined University and Faculty filtering
            bool hasUniversityFilter = searchDto.UniversityIds != null && searchDto.UniversityIds.Any();
            bool hasFacultyFilter = searchDto.FacultyNames != null && searchDto.FacultyNames.Any();

            if (hasUniversityFilter && hasFacultyFilter)
            {
                // Both filters applied: Faculty must match name AND belong to selected University AND match user's city
                query = query.Where(u => u.StudyProgram.FacultyStudyPrograms
                    .Any(fsp => searchDto.FacultyNames.Contains(fsp.Faculty.Name)
                             && searchDto.UniversityIds.Contains(fsp.Faculty.UniversityId)
                             && fsp.Faculty.City == u.City)
                );
            }
            else if (hasFacultyFilter)
            {
                // Only Faculty filter: Match faculty name and user's city
                query = query.Where(u => u.StudyProgram.FacultyStudyPrograms
                    .Any(fsp => searchDto.FacultyNames.Contains(fsp.Faculty.Name)
                             && fsp.Faculty.City == u.City)
                );
            }
            else if (hasUniversityFilter)
            {
                // Only University filter: Match university and user's city
                query = query.Where(u => u.StudyProgram.FacultyStudyPrograms
                    .Any(fsp => searchDto.UniversityIds.Contains(fsp.Faculty.UniversityId)
                             && fsp.Faculty.City == u.City)
                );
            }

            if (searchDto.InterestNames != null && searchDto.InterestNames.Any())
            {
                query = query.Where(u => u.UserInterests
                    .Any(ui => searchDto.InterestNames.Select(n => n.ToLower()).Contains(ui.Interest.Name.ToLower())));
            }

            if (searchDto.ActivityTypes != null && searchDto.ActivityTypes.Any())
            {
                query = query.Where(u => u.UserInterests
                    .Any(ui => searchDto.ActivityTypes.Contains(ui.Interest.Category)));
            }

            int totalCount = await query.CountAsync();

            query = query.OrderBy(u => u.FirstName);

            var paginatedQuery = query
                .Skip((searchDto.PageNumber - 1) * searchDto.PageSize)
                .Take(searchDto.PageSize);

            var users = await paginatedQuery.ToListAsync();

            return new Tuple<List<User>, int>(users, totalCount);
        }
    }
}