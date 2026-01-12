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

        public async Task<User?> GetUserByEmailAsync(string email)
        {
            return await _context.Users.FirstOrDefaultAsync(x => x.Email == email);
        }

        public async Task<User?> GetByEmailAsync(string email)
        {
            return await _context.Users
                .FirstOrDefaultAsync(u => u.Email == email);
        }

        public async Task<User?> InsertUserAsync(User user)
        {
            await _context.Users.AddAsync(user);
            int result = await _context.SaveChangesAsync();
            return result > 0 ? user : null;
        }

        public async Task<bool> EmailExistsAsync(string email)
        {
            return await _context.Users.AnyAsync(x => x.Email == email);
        }

        public async Task<User?> GetUserByVerificationTokenAsync(string token)
        {
            return await _context.Users.FirstOrDefaultAsync(x => x.VerificationToken == token);
        }

        public async Task UpdateUserAsync(User user)
        {
            _context.Users.Update(user);
            await _context.SaveChangesAsync();
        }

        public async Task<User?> GetUserByRefreshTokenAsync(string refreshToken)
        {
            return await _context.Users.FirstOrDefaultAsync(u => u.RefreshToken == refreshToken);
        }

        public async Task<long?> GetOrCreateFacultyStudyProgramAsync(long universityId, long facultyId, long programId)
        {
            try
            {
                var existingProgram = await _context.FacultyStudyPrograms
                    .FirstOrDefaultAsync(fsp =>
                        fsp.FacultyId == facultyId &&
                        fsp.StudyProgramId == programId);

                if (existingProgram != null)
                {
                    return existingProgram.Id;
                }

                var facultyExists = await _context.Faculties.AnyAsync(f => f.Id == facultyId);
                var programExists = await _context.StudyPrograms.AnyAsync(sp => sp.Id == programId);

                if (!facultyExists || !programExists)
                {
                    return null;
                }

                var newProgram = new FacultyStudyProgram
                {
                    FacultyId = facultyId,
                    StudyProgramId = programId
                };

                await _context.FacultyStudyPrograms.AddAsync(newProgram);
                await _context.SaveChangesAsync();

                return newProgram.Id;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"Greška pri kreiranju FacultyStudyProgram: {ex.Message}");
                return null;
            }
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
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.Faculty)
                        .ThenInclude(f => f.University)
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp.StudyProgram);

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

            bool hasUniversityFilter = searchDto.UniversityIds != null && searchDto.UniversityIds.Any();
            bool hasFacultyFilter = searchDto.FacultyNames != null && searchDto.FacultyNames.Any();

            if (hasUniversityFilter && hasFacultyFilter)
            {
                // Both filters: Faculty name AND University must match
                query = query.Where(u => u.FacultyStudyProgram != null
                                      && searchDto.FacultyNames.Contains(u.FacultyStudyProgram.Faculty.Name)
                                      && searchDto.UniversityIds.Contains(u.FacultyStudyProgram.Faculty.UniversityId));
            }
            else if (hasFacultyFilter)
            {
                // Only Faculty filter
                query = query.Where(u => u.FacultyStudyProgram != null
                                      && searchDto.FacultyNames.Contains(u.FacultyStudyProgram.Faculty.Name));
            }
            else if (hasUniversityFilter)
            {
                // Only University filter
                query = query.Where(u => u.FacultyStudyProgram != null
                                      && searchDto.UniversityIds.Contains(u.FacultyStudyProgram.Faculty.UniversityId));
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
        //test naloga 
        public async Task<bool> UpdateUserLocationAsync(long userId, double latitude, double longitude, DateTime timestamp)
        {
            try
            {
                var user = await _context.Users.FindAsync(userId);

                if (user == null)
                    return false;

                user.Latitude = latitude;
                user.Longitude = longitude;
                user.LastLocationUpdate = timestamp;

                await _context.SaveChangesAsync();
                return true;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"Greška pri ažuriranju lokacije: {ex.Message}");
                return false;
            }
        }
        public async Task<List<NearbyUserDto>> GetNearbyUsersAsync(
           long currentUserId,
           double radiusInKm = 1.0,
           NearbyUsersFilterDto? filters = null)
        {
            try
            {
                var currentUser = await _context.Users.FindAsync(currentUserId);

                if (currentUser == null || !currentUser.Latitude.HasValue || !currentUser.Longitude.HasValue)
                {
                    return new List<NearbyUserDto>();
                }

                var currentLat = currentUser.Latitude.Value;
                var currentLon = currentUser.Longitude.Value;

                var query = _context.Users
                    .Where(u => u.Id != currentUserId
                             && u.Latitude.HasValue
                             && u.Longitude.HasValue
                             && u.LastLocationUpdate.HasValue)
                    .Include(u => u.FacultyStudyProgram)
                        .ThenInclude(fsp => fsp.Faculty)
                            .ThenInclude(f => f.University)
                    .Include(u => u.FacultyStudyProgram)
                        .ThenInclude(fsp => fsp.StudyProgram)
                    .Include(u => u.UserInterests)
                        .ThenInclude(ui => ui.Interest)
                    .AsQueryable();

                if (filters != null)
                {
                    // City filter
                    if (filters.Cities != null && filters.Cities.Any())
                    {
                        query = query.Where(u => filters.Cities.Contains(u.City));
                    }

                    // Gender filter
                    if (filters.Genders != null && filters.Genders.Any())
                    {
                        query = query.Where(u => filters.Genders.Contains(u.Gender));
                    }

                    // Study level filter
                    if (filters.StudyLevels != null && filters.StudyLevels.Any())
                    {
                        query = query.Where(u => filters.StudyLevels.Contains(u.StudyLevel));
                    }

                    // University filter
                    if (filters.UniversityIds != null && filters.UniversityIds.Any())
                    {
                        query = query.Where(u => u.FacultyStudyProgram != null
                                              && filters.UniversityIds.Contains(u.FacultyStudyProgram.Faculty.UniversityId));
                    }

                    // Faculty filter
                    if (filters.FacultyIds != null && filters.FacultyIds.Any())
                    {
                        query = query.Where(u => u.FacultyStudyProgram != null
                                              && filters.FacultyIds.Contains(u.FacultyStudyProgram.FacultyId));
                    }

                    // Interest filter - user must have at least one of the selected interests
                    if (filters.InterestIds != null && filters.InterestIds.Any())
                    {
                        query = query.Where(u => u.UserInterests.Any(ui => filters.InterestIds.Contains(ui.InterestId)));
                    }
                }

                var usersWithLocation = await query.ToListAsync();

                var nearbyUsers = new List<NearbyUserDto>();
                var random = new Random();

                foreach (var user in usersWithLocation)
                {
                    var distance = CalculateDistance(currentLat, currentLon, user.Latitude!.Value, user.Longitude!.Value);

                    var maxDistance = filters?.MaxDistanceInMeters ?? radiusInKm * 1000;
                    if (distance > maxDistance)
                    {
                        continue;
                    }

                    var offsetLat = (random.NextDouble() * 0.0018) - 0.0009;
                    var offsetLon = (random.NextDouble() * 0.0018) - 0.0009;

                    nearbyUsers.Add(new NearbyUserDto
                    {
                        UserId = user.Id,
                        FirstName = user.FirstName,
                        LastName = user.LastName,
                        Picture = user.Picture,
                        Gender = user.Gender,
                        City = user.City,
                        StudyLevel = user.StudyLevel,

                        UniversityName = user.FacultyStudyProgram?.Faculty?.University?.Name,
                        UniversityId = user.FacultyStudyProgram?.Faculty?.UniversityId,
                        FacultyName = user.FacultyStudyProgram?.Faculty?.Name,
                        FacultyId = user.FacultyStudyProgram?.FacultyId,
                        ProgramName = user.FacultyStudyProgram?.StudyProgram?.Name,
                        ProgramId = user.FacultyStudyProgram?.StudyProgramId,

                        Interests = user.UserInterests?.Select(ui => new UserInterestDto
                        {
                            InterestId = ui.InterestId,
                            Name = ui.Interest.Name,
                            Category = ui.Interest.Category
                        }).ToList() ?? new List<UserInterestDto>(),

                        Latitude = user.Latitude.Value + offsetLat,
                        Longitude = user.Longitude.Value + offsetLon,
                        DistanceInMeters = Math.Round(distance, 2),
                        LastLocationUpdate = user.LastLocationUpdate
                    });
                }

                return nearbyUsers.OrderBy(u => u.DistanceInMeters).ToList();
            }
            catch (Exception ex)
            {
                Console.WriteLine($"Greška pri dohvatanju nearby korisnika: {ex.Message}");
                return new List<NearbyUserDto>();
            }
        }

        private double CalculateDistance(double lat1, double lon1, double lat2, double lon2)
        {
            const double R = 6371000; // Earth radius in meters

            var dLat = ToRadians(lat2 - lat1);
            var dLon = ToRadians(lon2 - lon1);

            var a = Math.Sin(dLat / 2) * Math.Sin(dLat / 2) +
                    Math.Cos(ToRadians(lat1)) * Math.Cos(ToRadians(lat2)) *
                    Math.Sin(dLon / 2) * Math.Sin(dLon / 2);

            var c = 2 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1 - a));

            return R * c;
        }

        private double ToRadians(double degrees)
        {
            return degrees * Math.PI / 180.0;
        }
    }
}