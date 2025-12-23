using MapsterMapper;
using Meadow.Models.Configuration;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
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

        public UserService(UserRepository repository, IWebHostEnvironment webHostEnvironment, IMapper mapper, IEmailService emailService, IOptions<JwtSettings> jwtSettings)
        {
            _webHostEnvironment = webHostEnvironment;
            _repository = repository;
            _mapper = mapper;
            _emailService = emailService;
            _jwtSettings = jwtSettings.Value;
        }

        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }


        public async Task<UserProfileDto?> GetUserByIdAsync(long id)
        {
            var user =  await _repository.GetUserByIdAsync(id);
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
                ProgramName = user.FacultyStudyProgram.StudyProgram.Name,
                FacultyName = user.FacultyStudyProgram.Faculty.Name,
                UniversityName = user.FacultyStudyProgram.Faculty.University.Name,
                UserInterests = user.UserInterests.Select(i => i.InterestId).ToList()
            };
            return userDto;
        }

        public async Task<String> UpdateProfileAsync(UserProfileDto dto)
        {
            return await _repository.UpdateProfileAsync(dto);
        }

        public async Task<string> UploadProfilePictureAsync(long userId, IFormFile file)
        {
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
                        return "Error";
                    }
                }
            }

            user.Picture = dbPath;
            await _repository.SaveChangesAsync();

            return dbPath;
        }

        public async Task<string> ChangePasswordAsync(ChangePasswordDto dto)
        {
            var user = await _repository.GetOnlyUserByIdAsync(dto.UserId);
            if (user == null) return "Korisnik ne postoji.";

            bool currentOk = BCrypt.Net.BCrypt.Verify(dto.CurrentPassword, user.Password);
            if (!currentOk) return "Trenutna šifra je neispravna.";

            if (dto.CurrentPassword == dto.NewPassword)
                return "Nova šifra mora biti različita od stare.";

            user.Password = BCrypt.Net.BCrypt.HashPassword(dto.NewPassword);

            await _repository.SaveChangesAsync();
            return "Uspešno promenjena šifra.";
        }

        public async Task<List<Interest>> GetAllInterestsAsync()
        {
            return await _repository.GetAllInterestsAsync();
        }

        public async Task<string> UpdateInterestsAsync(UpdateInterestDto dto)
        {
            return await _repository.UpdateInterestsAsync(dto);
        }

        public async Task<User?> GetUserByEmailAsync(string email)
        {
            return await _repository.GetUserByEmailAsync(email);
        }

        public async Task<UserResponseDto?> InsertNewUserAsync(UserInsertRequestDto user)
        {
            var exists = await _repository.EmailExistsAsync(user.Email);
            if (exists)
                throw new Exception("EMAIL_EXISTS");

            var userEntity = _mapper.Map<User>(user);

            var hashedPassword = BCrypt.Net.BCrypt.HashPassword(userEntity.Password);
            userEntity.Password = hashedPassword;

            userEntity.VerificationToken = Convert.ToBase64String(RandomNumberGenerator.GetBytes(64));
            userEntity.VerificationTokenExpires = DateTime.UtcNow.AddHours(24);

            var insertedUser = await _repository.InsertUserAsync(userEntity);

            if (insertedUser != null)
            {
                var encodedToken = Uri.EscapeDataString(userEntity.VerificationToken);

                var verifyUrl = $"http://192.168.0.150:5051/api/user/verify?token={encodedToken}";

                await _emailService.SendVerificationEmail(
                    recipientEmail: userEntity.Email,
                    verificationUrl: verifyUrl
                );

                return _mapper.Map<UserResponseDto>(insertedUser);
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

            var resetUrl = $"http://192.168.0.150:5051/reset-password?token={encodedToken}";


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
            new Claim("lastName", user.LastName ?? "")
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
        public async Task<(bool Success, string Message, string? JwtToken, string? RefreshToken)>
        LoginAsync(LoginRequestDto request)
        {
            var user = await _repository.GetUserByEmailAsync(request.Email);

            if (user == null)
                return (false, "Pogrešan email ili lozinka.", null, null);
            
            if (!user.Verified)
                return (false, "Korisnik nije verifikovan.", null, null);

            bool passwordOk = BCrypt.Net.BCrypt.Verify(request.Password, user.Password);
            if (!passwordOk)
                return (false, "Pogrešan email ili lozinka.", null, null);

            var jwtToken = GenerateJwtToken(user, _jwtSettings);
            var refreshToken = GenerateRefreshToken();

            user.RefreshToken = refreshToken;
            user.RefreshTokenCreated = DateTime.UtcNow;
            user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

            await _repository.UpdateUserAsync(user);

            return (true, "OK", jwtToken, refreshToken);
        }
     


        public async Task<PaginationResponse<UserSearchResponseDto>> SearchUsersAsync(UserSearchRequestDto searchDto) 
        {
            var (users, totalCount) = await _repository.SearchUsersAsync(searchDto);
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
    }
}