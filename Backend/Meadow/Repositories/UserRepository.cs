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
            return await _context.Interests
                .Include(u => u.UserInterests)
                .Include(m => m.MeetingInterests)
                .ToListAsync();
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

        public async Task<(List<User>, int)> SearchUsersAsync(UserSearchRequestDto searchDto, long currentUserId)
        {
            var blockedUserIds = await GetBlockedUserIdsAsync(currentUserId);

            var query = _context.Users
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp!.Faculty)
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp!.StudyProgram)
                .Include(u => u.FacultyStudyProgram)
                    .ThenInclude(fsp => fsp!.Faculty.University)
                .Include(u => u.UserInterests)
                    .ThenInclude(ui => ui.Interest)
                .Where(u => u.Id != currentUserId && u.FirstName != null && u.FirstName != "")
                .Where(u => !blockedUserIds.Contains(u.Id))
                .AsQueryable();

            Console.WriteLine("AAAAAAAAAAAAA");
            Console.WriteLine(currentUserId);

            // Pretraga po imenu i prezimenu
            if (!string.IsNullOrWhiteSpace(searchDto.SearchTerm))
            {
                var searchTerm = searchDto.SearchTerm.ToLower().Trim();
                query = query.Where(u =>
                    (u.FirstName != null && u.FirstName.ToLower().Contains(searchTerm)) ||
                    (u.LastName != null && u.LastName.ToLower().Contains(searchTerm)) ||
                    (u.FirstName != null && u.LastName != null &&
                     (u.FirstName + " " + u.LastName).ToLower().Contains(searchTerm))
                );
            }

            if (searchDto.Cities != null && searchDto.Cities.Any())
                query = query.Where(u => searchDto.Cities.Contains(u.City!));

            if (searchDto.Genders != null && searchDto.Genders.Any())
                query = query.Where(u => searchDto.Genders.Contains(u.Gender!));

            if (searchDto.StudyLevels != null && searchDto.StudyLevels.Any())
                query = query.Where(u => searchDto.StudyLevels.Contains(u.StudyLevel!));

            if (searchDto.UniversityIds != null && searchDto.UniversityIds.Any())
                query = query.Where(u => u.FacultyStudyProgram != null &&
                                       searchDto.UniversityIds.Contains(u.FacultyStudyProgram.Faculty.UniversityId));

            if (searchDto.FacultyNames != null && searchDto.FacultyNames.Any())
                query = query.Where(u => u.FacultyStudyProgram != null &&
                                       searchDto.FacultyNames.Contains(u.FacultyStudyProgram.Faculty.Name));

            if (searchDto.InterestNames != null && searchDto.InterestNames.Any())
                query = query.Where(u => u.UserInterests!.Any(ui =>
                    searchDto.InterestNames.Contains(ui.Interest.Name)));

            if (searchDto.ActivityTypes != null && searchDto.ActivityTypes.Any())
                query = query.Where(u => u.UserInterests!.Any(ui =>
                    searchDto.ActivityTypes.Contains(ui.Interest.Category)));

            var totalCount = await query.CountAsync();

            var users = await query
                .OrderBy(u => u.Id)
                .Skip((searchDto.PageNumber - 1) * searchDto.PageSize)
                .Take(searchDto.PageSize)
                .ToListAsync();

            return (users, totalCount);
        }

        public async Task<User?> GetUserByPasswordResetTokenAsync(string token)
        {
            return await _context.Users.FirstOrDefaultAsync(u => u.PasswordResetToken == token);
        }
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

                if (!user.OffsetLatitude.HasValue || !user.OffsetLongitude.HasValue)
                {
                    var random = new Random(userId.GetHashCode());
                    var offsetDistance = 0.000090 + (random.NextDouble() * 0.000090);
                    var offsetAngle = random.NextDouble() * 2 * Math.PI;

                    user.OffsetLatitude = offsetDistance * Math.Cos(offsetAngle);
                    user.OffsetLongitude = offsetDistance * Math.Sin(offsetAngle);
                }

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
                var blockedUserIds = await GetBlockedUserIdsAsync(currentUserId);
                var currentUser = await _context.Users.FindAsync(currentUserId);

                if (currentUser == null || !currentUser.Latitude.HasValue || !currentUser.Longitude.HasValue)
                {
                    return new List<NearbyUserDto>();
                }

                var currentLat = currentUser.Latitude.Value;
                var currentLon = currentUser.Longitude.Value;

                var sixtyMinutesAgo = DateTime.UtcNow.AddMinutes(-60);

                var query = _context.Users
                    .Include(u => u.FacultyStudyProgram)
                        .ThenInclude(fsp => fsp!.Faculty)
                            .ThenInclude(f => f.University)
                    .Include(u => u.FacultyStudyProgram)
                        .ThenInclude(fsp => fsp!.StudyProgram)
                    .Include(u => u.UserInterests)
                        .ThenInclude(ui => ui.Interest)
                    .Where(u => u.Id != currentUserId)
                    .Where(u => !blockedUserIds.Contains(u.Id))
                    .Where(u => u.Latitude != null && u.Longitude != null)
                    .AsQueryable();

                if (filters != null)
                {
                    if (filters.Cities != null && filters.Cities.Any())
                    {
                        query = query.Where(u => filters.Cities.Contains(u.City));
                    }

                    if (filters.Genders != null && filters.Genders.Any())
                    {
                        query = query.Where(u => filters.Genders.Contains(u.Gender));
                    }

                    if (filters.StudyLevels != null && filters.StudyLevels.Any())
                    {
                        query = query.Where(u => filters.StudyLevels.Contains(u.StudyLevel));
                    }

                    if (filters.UniversityIds != null && filters.UniversityIds.Any())
                    {
                        query = query.Where(u => u.FacultyStudyProgram != null
                                              && filters.UniversityIds.Contains(u.FacultyStudyProgram.Faculty.UniversityId));
                    }

                    if (filters.FacultyIds != null && filters.FacultyIds.Any())
                    {
                        query = query.Where(u => u.FacultyStudyProgram != null
                                              && filters.FacultyIds.Contains(u.FacultyStudyProgram.FacultyId));
                    }

                    if (filters.InterestIds != null && filters.InterestIds.Any())
                    {
                        query = query.Where(u => u.UserInterests.Any(ui => filters.InterestIds.Contains(ui.InterestId)));
                    }
                }

                var usersWithLocation = await query.ToListAsync();

                var nearbyUsers = new List<NearbyUserDto>();
                var maxDistance = filters?.MaxDistanceInMeters ?? radiusInKm * 1000;

                foreach (var user in usersWithLocation)
                {
                    var offsetLat = user.OffsetLatitude ?? 0;
                    var offsetLon = user.OffsetLongitude ?? 0;

                    var offsetUserLat = user.Latitude!.Value + offsetLat;
                    var offsetUserLon = user.Longitude!.Value + offsetLon;

                    var distance = CalculateDistance(currentLat, currentLon, offsetUserLat, offsetUserLon);

                    if (distance > maxDistance)
                    {
                        continue;
                    }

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

                        Latitude = offsetUserLat,
                        Longitude = offsetUserLon,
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
            const double R = 6371000;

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
        public async Task DeleteUserAsync(User user)
        {
            Console.WriteLine($"[UserRepository] 🗑️ Starting deletion of unverified user: {user.Email} (ID: {user.Id})");

            try
            {
                // 1. Obriši MessageReadReceipts
                var readReceipts = await _context.Set<MessageReadReceipt>()
                    .Where(r => r.UserId == user.Id)
                    .ToListAsync();
                if (readReceipts.Any())
                {
                    _context.RemoveRange(readReceipts);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {readReceipts.Count} MessageReadReceipts");
                }

                // 2. Obriši Messages koje je korisnik poslao
                var messages = await _context.Messages
                    .Where(m => m.SenderId == user.Id)
                    .ToListAsync();
                if (messages.Any())
                {
                    _context.Messages.RemoveRange(messages);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {messages.Count} Messages");
                }

                // 3. Obriši ChatParticipants
                var chatParticipants = await _context.Set<ChatParticipant>()
                    .Where(cp => cp.UserId == user.Id)
                    .ToListAsync();
                if (chatParticipants.Any())
                {
                    _context.RemoveRange(chatParticipants);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {chatParticipants.Count} ChatParticipants");
                }

                // 4. Obriši UserConnections
                var connections = await _context.Set<UserConnection>()
                    .Where(uc => uc.UserId == user.Id)
                    .ToListAsync();
                if (connections.Any())
                {
                    _context.RemoveRange(connections);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {connections.Count} UserConnections");
                }

                // 5. Obriši UserInterests
                var userInterests = await _context.UserInterests
                    .Where(ui => ui.UserId == user.Id)
                    .ToListAsync();
                if (userInterests.Any())
                {
                    _context.UserInterests.RemoveRange(userInterests);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {userInterests.Count} UserInterests");
                }

                // 6. Obriši UserBlocks (i kao Blocker i kao Blocked)
                var blocksAsBlocker = await _context.Set<UserBlock>()
                    .Where(ub => ub.BlockerId == user.Id)
                    .ToListAsync();
                var blocksAsBlocked = await _context.Set<UserBlock>()
                    .Where(ub => ub.BlockedId == user.Id)
                    .ToListAsync();

                if (blocksAsBlocker.Any() || blocksAsBlocked.Any())
                {
                    _context.RemoveRange(blocksAsBlocker);
                    _context.RemoveRange(blocksAsBlocked);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {blocksAsBlocker.Count + blocksAsBlocked.Count} UserBlocks");
                }

                // 7. Obriši UserReports (i kao Reporter i kao ReportedUser)
                var reportsAsReporter = await _context.Set<UserReport>()
                    .Where(ur => ur.ReporterId == user.Id)
                    .ToListAsync();
                var reportsAsReported = await _context.Set<UserReport>()
                    .Where(ur => ur.ReportedUserId == user.Id)
                    .ToListAsync();

                if (reportsAsReporter.Any() || reportsAsReported.Any())
                {
                    _context.RemoveRange(reportsAsReporter);
                    _context.RemoveRange(reportsAsReported);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {reportsAsReporter.Count + reportsAsReported.Count} UserReports");
                }

                // 8. Obriši UnbanRequests
                var unbanRequests = await _context.Set<UnbanRequest>()
                    .Where(ur => ur.UserId == user.Id)
                    .ToListAsync();
                if (unbanRequests.Any())
                {
                    _context.RemoveRange(unbanRequests);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {unbanRequests.Count} UnbanRequests");
                }

                // 9. Obriši UserBans
                var userBans = await _context.Set<UserBan>()
                    .Where(ub => ub.UserId == user.Id)
                    .ToListAsync();
                if (userBans.Any())
                {
                    _context.RemoveRange(userBans);
                    Console.WriteLine($"[UserRepository] 🗑️ Deleted {userBans.Count} UserBans");
                }

                // 10. Obriši profilnu sliku sa diska (ako postoji)
                if (!string.IsNullOrEmpty(user.Picture))
                {
                    try
                    {
                        // Assuming _webHostEnvironment is injected or you need to pass the path
                        var picturePath = Path.Combine(Directory.GetCurrentDirectory(), "wwwroot", user.Picture.TrimStart('/'));
                        if (File.Exists(picturePath))
                        {
                            File.Delete(picturePath);
                            Console.WriteLine($"[UserRepository] 🗑️ Deleted profile picture: {user.Picture}");
                        }
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserRepository] ⚠️ Failed to delete profile picture: {ex.Message}");
                    }
                }

                // 11. Konačno obriši User-a
                _context.Users.Remove(user);
                var deletedRows = await _context.SaveChangesAsync();

                Console.WriteLine($"[UserRepository] ✅ User and all related data deleted successfully ({deletedRows} total changes)");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[UserRepository] ❌ Error during user deletion: {ex.Message}");
                Console.WriteLine($"[UserRepository] StackTrace: {ex.StackTrace}");
                throw;
            }
        }
        public async Task<User?> GetUserByEmailWithVerificationStatusAsync(string email)
        {
            return await _context.Users
                .FirstOrDefaultAsync(x => x.Email == email);
        }

        public async Task<List<long>> GetBlockedUserIdsAsync(long userId)
        {
            var blockedUserIds = await _context.UserBlocks
                .Where(b => b.BlockerId == userId || b.BlockedId == userId)
                .Select(b => b.BlockerId == userId ? b.BlockedId : b.BlockerId)
                .Distinct()
                .ToListAsync();

            return blockedUserIds;
        }
    }
}