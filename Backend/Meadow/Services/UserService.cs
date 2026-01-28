using MapsterMapper;
using Meadow.Common.ConfigProvider;
using Meadow.Models.Configuration;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
using Meadow.Services.ExternalSystems.MLService;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Security.Cryptography;
using System.Text;
using Microsoft.AspNetCore.Hosting;


namespace Meadow.Services
{
    public class UserService
    {
        private readonly UserRepository _repository;
        private readonly IMapper _mapper;
        private readonly IEmailService _emailService;
        private readonly JwtSettings _jwtSettings;
        private readonly IWebHostEnvironment _webHostEnvironment;
        private readonly IMLService _mlService;

        public UserService(
            UserRepository repository,
            IWebHostEnvironment webHostEnvironment,
            IMapper mapper,
            IEmailService emailService,
            IOptions<JwtSettings> jwtSettings,
            IMLService mlService)
        {
            _webHostEnvironment = webHostEnvironment;
            _repository = repository;
            _mapper = mapper;
            _emailService = emailService;
            _jwtSettings = jwtSettings.Value;
            _mlService = mlService;
        }

        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }


        public async Task<UserProfileDto?> GetUserByIdAsync(long id)
        {
            Console.WriteLine($"UZIMAM ID {id} asd\n");

            var user = await _repository.GetUserByIdAsync(id);
            if (user == null) return null;

            var userDto = new UserProfileDto
            {
                Id = user.Id,
                FirstName = user.FirstName,
                LastName = user.LastName,
                Email = user.Email,
                Verified = user.Verified,
                Picture = user.Picture,
                City = user.City,
                StudyLevel = user.StudyLevel,
                Gender = user.Gender,

                // Safely access nested navigation properties with null checks
                ProgramName = user.FacultyStudyProgram?.StudyProgram?.Name,
                FacultyName = user.FacultyStudyProgram?.Faculty?.Name,
                UniversityName = user.FacultyStudyProgram?.Faculty?.University?.Name,

                // Safely handle UserInterests collection
                UserInterests = user.UserInterests?.Select(i => i.InterestId).ToList() ?? new List<long>(),

                // Handle null Role with null-coalescing operator
                Role = user.Role ?? "User"
            };

            return userDto;
        }

        public async Task<String> UpdateProfileAsync(UserProfileDto dto)
        {
            var result = await _repository.UpdateProfileAsync(dto);

            // If update was successful AND interests were provided, regenerate embeddings
            if (result == "Profil je ažuriran")
            {
                _ = Task.Run(async () =>
                {
                    try
                    {
                        await Task.Delay(500); // Small delay to ensure DB commit
                        var success = await _mlService.GenerateUserEmbeddingAsync(dto.Id);
                        if (success)
                        {
                            Console.WriteLine($"[UserService] Successfully regenerated embeddings after profile update for user {dto.Id}");
                        }
                        else
                        {
                            Console.WriteLine($"[UserService] Failed to regenerate embeddings after profile update for user {dto.Id}");
                        }
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserService] Error regenerating embeddings after profile update: {ex.Message}");
                    }
                });
            }

            return result;
        }

        public async Task<string> UploadProfilePictureAsync(long userId, IFormFile file)
        {
            // CV MODERATION - Koristi MLService
            try
            {
                var moderationResult = await _mlService.AnalyzeImageAsync(file);

                if (moderationResult == null)
                {
                    Console.WriteLine($"[UserService] CV moderation service unavailable for user {userId}");
                    return "ERROR: Servis za proveru slike nije dostupan. Molimo pokušajte ponovo.";
                }

                if (!moderationResult.IsApproved)
                {
                    var rejectionMessage = moderationResult.RejectionMessage ?? "Slika nije prošla proveru.";
                    Console.WriteLine($"[UserService] Image rejected for user {userId}. Reason: {moderationResult.Reason}");
                    return $"REJECTED: {rejectionMessage}";
                }

                Console.WriteLine($"[UserService] Image approved for user {userId}. Scores - Faces: {moderationResult.Scores?.Faces}, Confidence: {moderationResult.Scores?.FaceConfidence}, NSFW: {moderationResult.Scores?.Nsfw}");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[UserService] Error during image moderation for user {userId}: {ex.Message}");
                return "ERROR: Greška pri proveri slike. Molimo pokušajte ponovo.";
            }

            var uploadsFolder = Path.Combine(_webHostEnvironment.WebRootPath, "images", "profiles");
            if (!Directory.Exists(uploadsFolder))
            {
                Directory.CreateDirectory(uploadsFolder);
            }

            var uniqueFileName = Guid.NewGuid().ToString() + "_" + file.FileName;
            var filePath = Path.Combine(uploadsFolder, uniqueFileName);

            using (var stream = new FileStream(filePath, FileMode.Create))
            {
                await file.CopyToAsync(stream);
            }

            var dbPath = $"/images/profiles/{uniqueFileName}";

            var user = await _repository.GetOnlyUserByIdAsync(userId);
            if (!string.IsNullOrEmpty(user.Picture))
            {
                var oldFilePath = Path.Combine(_webHostEnvironment.WebRootPath, user.Picture.TrimStart('/'));
                if (System.IO.File.Exists(oldFilePath))
                {
                    try
                    {
                        System.IO.File.Delete(oldFilePath);
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserService] Greška pri brisanju stare slike: {ex.Message}");
                    }
                }
            }

            user.Picture = dbPath;
            await _repository.SaveChangesAsync();
            Console.WriteLine(dbPath);

            return dbPath;
        }

        public async Task<ChangePasswordResponseDto> ChangePasswordAsync(ChangePasswordDto dto)
        {
            var user = await _repository.GetOnlyUserByIdAsync(dto.UserId);
            if (user == null)
                return new ChangePasswordResponseDto
                {
                    Success = false,
                    Message = "Korisnik ne postoji."
                };

            bool currentOk = BCrypt.Net.BCrypt.Verify(dto.CurrentPassword, user.Password);
            if (!currentOk)
                return new ChangePasswordResponseDto
                {
                    Success = false,
                    Message = "Trenutna šifra je neispravna."
                };

            if (dto.CurrentPassword == dto.NewPassword)
                return new ChangePasswordResponseDto
                {
                    Success = false,
                    Message = "Nova šifra mora biti različita od stare."
                };

            user.Password = BCrypt.Net.BCrypt.HashPassword(dto.NewPassword);

            await _repository.SaveChangesAsync();
            return new ChangePasswordResponseDto
            {
                Success = true,
                Message = "Uspešno promenjena šifra."
            };
        }

        public async Task<List<Interest>> GetAllInterestsAsync()
        {
            return await _repository.GetAllInterestsAsync();
        }

        public async Task<string> UpdateInterestsAsync(UpdateInterestDto dto)
        {
            var result = await _repository.UpdateInterestsAsync(dto);

            // Regenerate embeddings after interest update (fire-and-forget)
            if (result == "Azurirana interesovanja")
            {
                _ = Task.Run(async () =>
                {
                    try
                    {
                        await Task.Delay(500); // Small delay to ensure DB commit
                        var success = await _mlService.GenerateUserEmbeddingAsync(dto.UserId);
                        if (success)
                        {
                            Console.WriteLine($"[UserService] Successfully regenerated embeddings for user {dto.UserId}");
                        }
                        else
                        {
                            Console.WriteLine($"[UserService] Failed to regenerate embeddings for user {dto.UserId}");
                        }
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserService] Error regenerating embeddings: {ex.Message}");
                    }
                });
            }

            return result;
        }

        public async Task<User?> GetUserByEmailAsync(string email)
        {
            return await _repository.GetUserByEmailAsync(email);
        }

        public async Task<UserResponseDto?> InsertNewUserAsync(UserInsertRequestDto user)
        {
            // Proveri da li email postoji
            var existingUser = await _repository.GetUserByEmailWithVerificationStatusAsync(user.Email);

            if (existingUser != null)
            {
                // Ako je korisnik već VERIFIKOVAN, ne dozvoli duplikat
                if (existingUser.Verified)
                {
                    Console.WriteLine($"[UserService] ❌ Email {user.Email} već postoji i VERIFIKOVAN je!");
                    throw new Exception("EMAIL_EXISTS");
                }

                // Ako korisnik NIJE verifikovan, obriši stari nalog
                Console.WriteLine($"[UserService] 🔄 Email {user.Email} postoji ali NIJE verifikovan. Brišem stari nalog...");
                await _repository.DeleteUserAsync(existingUser);
                Console.WriteLine($"[UserService] ✅ Stari neverifikovani nalog obrisan. Nastavljam sa registracijom...");
            }

            var userEntity = _mapper.Map<User>(user);

            var hashedPassword = BCrypt.Net.BCrypt.HashPassword(userEntity.Password);
            userEntity.Password = hashedPassword;

            userEntity.VerificationToken = Convert.ToBase64String(RandomNumberGenerator.GetBytes(64));
            userEntity.VerificationTokenExpires = DateTime.UtcNow.AddHours(24);

            var insertedUser = await _repository.InsertUserAsync(userEntity);

            if (insertedUser != null)
            {
                var encodedToken = Uri.EscapeDataString(userEntity.VerificationToken);

                //var verifyUrl = $"http://192.168.0.26:5000/api/user/verify?token={encodedToken}";
                //var verifyUrl = $"http://192.168.0.27:5051/api/user/verify?token={encodedToken}";

                var verifyUrl = $"{ConfigProvider.AppBaseUrl}/api/user/verify?token={encodedToken}";

                await _emailService.SendVerificationEmail(
                    recipientEmail: userEntity.Email,
                    verificationUrl: verifyUrl
                );

                Console.WriteLine($"[UserService] ✅ Novi korisnik registrovan: {userEntity.Email}");

                return new UserResponseDto
                {
                    Email = insertedUser.Email,
                    Id = insertedUser.Id,
                };
            }

            return null;
        }

        public async Task<(bool Success, string Message)> MarkUserAsVerifiedAsync(string verificationToken)
        {
            var user = await _repository.GetUserByVerificationTokenAsync(verificationToken);

            if (user == null)
                return (false, "Neispravan verifikacioni token.");

            if (user.VerificationTokenExpires < DateTime.UtcNow)
                return (false, "Verifikacioni token je istekao.");

            user.Verified = true;
            await _repository.UpdateUserAsync(user);

            return (true, "OK");
        }

        public async Task<(bool Success, string Message, string? JwtToken, string? RefreshToken)> GenerateTokensForVerifiedUserAsync(string verificationToken)
        {
            var user = await _repository.GetUserByVerificationTokenAsync(verificationToken);

            if (user == null)
                return (false, "Neispravan verifikacioni token.", null, null);

            if (user.VerificationTokenExpires < DateTime.UtcNow)
                return (false, "Verifikacioni token je istekao.", null, null);

            if (!user.Verified)
                return (false, "Korisnik nije verifikovan.", null, null);

            var jwtToken = GenerateJwtToken(user, _jwtSettings);
            var refreshToken = GenerateRefreshToken();

            user.RefreshToken = refreshToken;
            user.RefreshTokenCreated = DateTime.UtcNow;
            user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

            user.VerificationToken = null;
            user.VerificationTokenExpires = null;

            await _repository.UpdateUserAsync(user);

            return (true, "OK", jwtToken, refreshToken);
        }

        public async Task<(bool Success, string Message, string? JwtToken, string? RefreshToken)> RefreshTokensAsync(string refreshToken)
        {
            if (string.IsNullOrWhiteSpace(refreshToken))
                return (false, "Nije prosleđen refresh token.", null, null);

            var user = await _repository.GetUserByRefreshTokenAsync(refreshToken);

            if (user == null)
                return (false, "Refresh token ne postoji ili je neispravan.", null, null);

            if (user.RefreshTokenExpires < DateTime.UtcNow)
                return (false, "Refresh token je istekao.", null, null);

            var newJwt = GenerateJwtToken(user, _jwtSettings);

            var newRefresh = GenerateRefreshToken();

            user.RefreshToken = newRefresh;
            user.RefreshTokenCreated = DateTime.UtcNow;
            user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

            await _repository.UpdateUserAsync(user);

            return (true, "OK", newJwt, newRefresh);
        }

        public async Task<(bool Success, string Message)> ForgotPasswordAsync(string email)
        {
            const string okMsg = "Ako nalog postoji, email sa uputstvom je poslat.";

            if (string.IsNullOrWhiteSpace(email))
                return (true, okMsg);

            var user = await _repository.GetUserByEmailAsync(email);
            if (user == null)
                return (true, okMsg);

            user.PasswordResetToken = Convert.ToBase64String(RandomNumberGenerator.GetBytes(64));
            user.PasswordResetTokenExpires = DateTime.UtcNow.AddHours(1);

            await _repository.UpdateUserAsync(user);

            var encodedToken = Uri.EscapeDataString(user.PasswordResetToken);

            var resetUrl = $"{ConfigProvider.AppBaseUrl}/api/user/reset-password-redirect?token={encodedToken}";
            //var resetUrl = $"http://192.168.0.26:5000/api/user/reset-password-redirect?token={encodedToken}";

            await _emailService.SendPasswordResetEmail(user.Email, resetUrl);

            return (true, okMsg);
        }

        public async Task<(bool Success, string Message)> ResetPasswordAsync(string token, string newPassword)
        {
            if (string.IsNullOrWhiteSpace(token) || string.IsNullOrWhiteSpace(newPassword))
                return (false, "Neispravan zahtev.");

            var user = await _repository.GetUserByPasswordResetTokenAsync(token);
            if (user == null)
                return (false, "Token je neispravan.");

            if (user.PasswordResetTokenExpires == null || user.PasswordResetTokenExpires < DateTime.UtcNow)
                return (false, "Token je istekao.");

            user.Password = BCrypt.Net.BCrypt.HashPassword(newPassword);
            user.PasswordResetToken = null;
            user.PasswordResetTokenExpires = null;

            await _repository.UpdateUserAsync(user);

            return (true, "Šifra je uspešno promenjena.");
        }

        private string GenerateJwtToken(User user, JwtSettings jwtSettings)
        {
            var tokenHandler = new JwtSecurityTokenHandler();
            var key = Encoding.UTF8.GetBytes(jwtSettings.Secret);

            bool profileCompleted = !string.IsNullOrEmpty(user.FirstName);

            var tokenDescriptor = new SecurityTokenDescriptor
            {
                Subject = new ClaimsIdentity(new Claim[]
                {
                    new Claim(JwtRegisteredClaimNames.Sub, user.Id.ToString()),
                    new Claim(JwtRegisteredClaimNames.Email, user.Email),
                    new Claim(JwtRegisteredClaimNames.Jti, Guid.NewGuid().ToString()),
                    new Claim("verified", user.Verified.ToString().ToLower()),
                    new Claim("profileCompleted", profileCompleted.ToString().ToLower()),
                    new Claim("firstName", user.FirstName ?? ""),
                    new Claim("lastName", user.LastName ?? ""),
                    new Claim(ClaimTypes.Role, user.Role)
                }),
                Expires = DateTime.UtcNow.AddMinutes(jwtSettings.ExpiryMinutes),
                Issuer = jwtSettings.Issuer,
                Audience = jwtSettings.Audience,
                SigningCredentials = new SigningCredentials(new SymmetricSecurityKey(key), SecurityAlgorithms.HmacSha256Signature)
            };

            var token = tokenHandler.CreateToken(tokenDescriptor);
            return tokenHandler.WriteToken(token);
        }

        private string GenerateRefreshToken()
        {
            var randomBytes = RandomNumberGenerator.GetBytes(64);
            return Convert.ToBase64String(randomBytes);
        }

        public async Task<LoginResponse> LoginAsync(LoginRequestDto request)
        {
            var existingUser = await _repository.GetByEmailAsync(request.Email);

            if (existingUser == null)
                return null;

            if (!existingUser.Verified)
                return null;
            if (existingUser.Password == request.Password || BCrypt.Net.BCrypt.Verify(request.Password, existingUser.Password))
            {
                bool banned = existingUser.IsBanned;
                bool profileCompleted = !string.IsNullOrEmpty(existingUser.FirstName) &&
                               !string.IsNullOrEmpty(existingUser.LastName) &&
                               !string.IsNullOrEmpty(existingUser.City) &&
                               !string.IsNullOrEmpty(existingUser.Gender) &&
                               !string.IsNullOrEmpty(existingUser.StudyLevel) &&
                               existingUser.FacultyStudyProgramId.HasValue;
                var jwtToken = GenerateJwtToken(existingUser, _jwtSettings);
                var refreshToken = GenerateRefreshToken();

                existingUser.RefreshToken = refreshToken;
                existingUser.RefreshTokenCreated = DateTime.UtcNow;
                existingUser.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

                await _repository.UpdateUserAsync(existingUser);
                return new LoginResponse
                {
                    Id = existingUser.Id,
                    Jwt = GenerateJwtToken(existingUser, _jwtSettings),
                    Role = existingUser.Role,
                    isBanned = banned,
                    RefreshToken = refreshToken,
                    ProfileCompleted = profileCompleted
                };
            }

            return null;
        }

        public async Task<PaginationResponse<UserSearchResponseDto>> SearchUsersAsync(UserSearchRequestDto searchDto,
    long currentUserId)
        {
            var (users, totalCount) = await _repository.SearchUsersAsync(searchDto, currentUserId);
            var userDtos = _mapper.Map<List<UserSearchResponseDto>>(users);

            var response = new PaginationResponse<UserSearchResponseDto>
            (
                items: userDtos,
                count: totalCount,
                pageNumber: searchDto.PageNumber,
                pageSize: searchDto.PageSize
            );

            return response;
        }

        public async Task<(bool Success, string Message, string? ProfileImageUrl)> SubmitAcademicDetailsAsync(
            long userId,
            string firstName,
            string lastName,
            string city,
            string gender,
            string studyLevel,
            long universityId,
            long facultyId,
            long programId,
            IFormFile? image)
        {
            try
            {
                var user = await _repository.GetOnlyUserByIdAsync(userId);
                if (user == null)
                {
                    return (false, "Korisnik nije pronađen.", null);
                }

                var facultyStudyProgramId = await _repository.GetOrCreateFacultyStudyProgramAsync(
                    universityId,
                    facultyId,
                    programId
                );

                if (facultyStudyProgramId == null)
                {
                    return (false, "Neispravna kombinacija univerziteta/fakulteta/programa.", null);
                }

                string? profileImagePath = null;
                if (image != null && image.Length > 0)
                {
                    // CV MODERATION - Koristi MLService
                    try
                    {
                        var moderationResult = await _mlService.AnalyzeImageAsync(image);

                        if (moderationResult == null)
                        {
                            return (false, "Servis za proveru slike nije dostupan. Molimo pokušajte ponovo.", null);
                        }

                        if (!moderationResult.IsApproved)
                        {
                            var rejectionMessage = moderationResult.RejectionMessage ?? "Slika nije prošla proveru.";
                            Console.WriteLine($"[UserService] Image rejected in SubmitAcademicDetails for user {userId}. Reason: {moderationResult.Reason}");
                            return (false, rejectionMessage, null);
                        }

                        Console.WriteLine($"[UserService] Image approved in SubmitAcademicDetails for user {userId}");
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserService] Error during CV moderation in SubmitAcademicDetails: {ex.Message}");
                        return (false, "Greška pri proveri slike. Molimo pokušajte ponovo.", null);
                    }

                    // Save image
                    var uploadsFolder = Path.Combine(_webHostEnvironment.WebRootPath, "images", "profiles");
                    if (!Directory.Exists(uploadsFolder))
                    {
                        Directory.CreateDirectory(uploadsFolder);
                    }

                    var fileExtension = Path.GetExtension(image.FileName);
                    var uniqueFileName = $"user_{userId}_{Guid.NewGuid()}{fileExtension}";
                    var filePath = Path.Combine(uploadsFolder, uniqueFileName);

                    if (!string.IsNullOrEmpty(user.Picture))
                    {
                        var oldFilePath = Path.Combine(_webHostEnvironment.WebRootPath, user.Picture.TrimStart('/'));
                        if (File.Exists(oldFilePath))
                        {
                            try
                            {
                                File.Delete(oldFilePath);
                            }
                            catch (Exception ex)
                            {
                                Console.WriteLine($"Greška pri brisanju stare slike: {ex.Message}");
                            }
                        }
                    }

                    using (var stream = new FileStream(filePath, FileMode.Create))
                    {
                        await image.CopyToAsync(stream);
                    }

                    profileImagePath = $"/images/profiles/{uniqueFileName}";
                }

                user.FirstName = firstName;
                user.LastName = lastName;
                user.City = city;
                user.Gender = gender;
                user.StudyLevel = studyLevel;
                user.FacultyStudyProgramId = facultyStudyProgramId;

                if (profileImagePath != null)
                {
                    user.Picture = profileImagePath;
                }

                await _repository.SaveChangesAsync();

                // Generate embeddings for new user profile (fire-and-forget)
                _ = Task.Run(async () =>
                {
                    try
                    {
                        await Task.Delay(1000);
                        var success = await _mlService.GenerateUserEmbeddingAsync(userId);
                        if (success)
                        {
                            Console.WriteLine($"[UserService] Successfully generated embeddings for user {userId}");
                        }
                        else
                        {
                            Console.WriteLine($"[UserService] Failed to generate embeddings for user {userId}");
                        }
                    }
                    catch (Exception ex)
                    {
                        Console.WriteLine($"[UserService] Error generating embeddings: {ex.Message}");
                    }
                });

                return (true, "Uspešno sačuvano.", profileImagePath);
            }
            catch (Exception ex)
            {
                return (false, $"Greška pri čuvanju: {ex.Message}", null);
            }
        }

        public async Task<(bool Success, string Message, string? JwtToken, string? RefreshToken)> GenerateTokensAfterProfileUpdateAsync(long userId)
        {
            try
            {
                var user = await _repository.GetOnlyUserByIdAsync(userId);

                if (user == null)
                    return (false, "Korisnik nije pronađen.", null, null);

                if (!user.Verified)
                    return (false, "Korisnik nije verifikovan.", null, null);

                var jwtToken = GenerateJwtToken(user, _jwtSettings);
                var refreshToken = GenerateRefreshToken();

                user.RefreshToken = refreshToken;
                user.RefreshTokenCreated = DateTime.UtcNow;
                user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

                await _repository.UpdateUserAsync(user);

                return (true, "OK", jwtToken, refreshToken);
            }
            catch (Exception ex)
            {
                return (false, $"Greška pri generisanju tokena: {ex.Message}", null, null);
            }
        }

        public async Task<LocationUpdateResponseDto> UpdateUserLocationAsync(long userId, LocationUpdateRequestDto request)
        {
            try
            {
                var timestamp = DateTimeOffset.FromUnixTimeMilliseconds(request.Timestamp).UtcDateTime;

                var success = await _repository.UpdateUserLocationAsync(
                    userId,
                    request.Latitude,
                    request.Longitude,
                    timestamp
                );

                if (!success)
                {
                    return new LocationUpdateResponseDto
                    {
                        Success = false,
                        Message = "Korisnik nije pronađen.",
                        UserId = userId
                    };
                }

                return new LocationUpdateResponseDto
                {
                    Success = true,
                    Message = "Lokacija uspešno ažurirana.",
                    LastUpdate = timestamp.ToString("yyyy-MM-dd HH:mm:ss"),
                    UserId = userId
                };
            }
            catch (Exception ex)
            {
                return new LocationUpdateResponseDto
                {
                    Success = false,
                    Message = $"Greška pri ažuriranju lokacije: {ex.Message}",
                    UserId = userId
                };
            }
        }

        public async Task<NearbyUsersResponseDto> GetNearbyUsersAsync(long currentUserId, NearbyUsersFilterDto? filters = null)
        {
            try
            {
                var currentUser = await _repository.GetOnlyUserByIdAsync(currentUserId);

                if (currentUser == null)
                {
                    return new NearbyUsersResponseDto
                    {
                        Success = false,
                        Message = "Korisnik nije pronađen.",
                        Users = new List<NearbyUserDto>(),
                        TotalCount = 0
                    };
                }

                if (!currentUser.Latitude.HasValue || !currentUser.Longitude.HasValue)
                {
                    return new NearbyUsersResponseDto
                    {
                        Success = false,
                        Message = "Vaša lokacija nije dostupna. Molimo omogućite praćenje lokacije.",
                        Users = new List<NearbyUserDto>(),
                        TotalCount = 0
                    };
                }

                // Pass filters to repository
                var nearbyUsers = await _repository.GetNearbyUsersAsync(currentUserId, 1.0, filters);

                // Generate metadata from FILTERED results
                var filterMetadata = GenerateFilterMetadata(nearbyUsers);

                return new NearbyUsersResponseDto
                {
                    Success = true,
                    Message = $"Pronađeno {nearbyUsers.Count} korisnika u blizini.",
                    Users = nearbyUsers,
                    TotalCount = nearbyUsers.Count,
                    FilterMetadata = filterMetadata
                };
            }
            catch (Exception ex)
            {
                Console.WriteLine($"Greška u GetNearbyUsersAsync: {ex.Message}");
                return new NearbyUsersResponseDto
                {
                    Success = false,
                    Message = $"Server greška: {ex.Message}",
                    Users = new List<NearbyUserDto>(),
                    TotalCount = 0
                };
            }
        }

        private NearbyUsersFilterMetadata GenerateFilterMetadata(List<NearbyUserDto> users)
        {
            var metadata = new NearbyUsersFilterMetadata();

            metadata.AvailableCities = users
                .Where(u => !string.IsNullOrEmpty(u.City))
                .Select(u => u.City!)
                .Distinct()
                .OrderBy(c => c)
                .ToList();

            metadata.AvailableGenders = users
                .Where(u => !string.IsNullOrEmpty(u.Gender))
                .Select(u => u.Gender!)
                .Distinct()
                .OrderBy(g => g)
                .ToList();

            metadata.AvailableStudyLevels = users
                .Where(u => !string.IsNullOrEmpty(u.StudyLevel))
                .Select(u => u.StudyLevel!)
                .Distinct()
                .OrderBy(s => s)
                .ToList();

            metadata.AvailableUniversities = users
                .Where(u => u.UniversityId.HasValue && !string.IsNullOrEmpty(u.UniversityName))
                .GroupBy(u => new { u.UniversityId, u.UniversityName })
                .Select(g => new FilterUniversityDto
                {
                    Id = g.Key.UniversityId!.Value,
                    Name = g.Key.UniversityName!,
                    UserCount = g.Count()
                })
                .OrderBy(u => u.Name)
                .ToList();

            metadata.AvailableFaculties = users
                .Where(u => u.FacultyId.HasValue && !string.IsNullOrEmpty(u.FacultyName))
                .GroupBy(u => new { u.FacultyId, u.FacultyName, u.UniversityId })
                .Select(g => new FilterFacultyDto
                {
                    Id = g.Key.FacultyId!.Value,
                    Name = g.Key.FacultyName!,
                    UniversityId = g.Key.UniversityId!.Value,
                    UserCount = g.Count()
                })
                .OrderBy(f => f.Name)
                .ToList();

            metadata.AvailableInterests = users
                .SelectMany(u => u.Interests)
                .GroupBy(i => new { i.InterestId, i.Name, i.Category })
                .Select(g => new FilterInterestDto
                {
                    Id = g.Key.InterestId,
                    Name = g.Key.Name,
                    Category = g.Key.Category,
                    UserCount = g.Count()
                })
                .OrderBy(i => i.Category)
                .ThenBy(i => i.Name)
                .ToList();

            return metadata;
        }
    }
}