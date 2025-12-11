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

namespace Meadow.Services
{
    public class UserService
    {
        private readonly UserRepository _repository;
        private readonly IMapper _mapper;
        private readonly IEmailService _emailService;
        private readonly JwtSettings _jwtSettings;

        public UserService(UserRepository repository, IMapper mapper, IEmailService emailService, IOptions<JwtSettings> jwtSettings)
        {
            _repository = repository;
            _mapper = mapper;
            _emailService = emailService;
            _jwtSettings = jwtSettings.Value;
        }

        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }

        public async Task<User?> GetUserByIdAsync(long id)
        {
            return await _repository.GetUserByIdAsync(id);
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

                var verifyUrl = $"http://192.168.0.26:5051/api/user/verify?token={encodedToken}";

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

            user.RefreshToken = BCrypt.Net.BCrypt.HashPassword(refreshToken);
            user.RefreshTokenCreated = DateTime.UtcNow;
            user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

            user.VerificationToken = null;
            user.VerificationTokenExpires = null;

            await _repository.UpdateUserAsync(user);

            return (true, "OK", jwtToken, refreshToken);
        }

        private string GenerateJwtToken(User user, JwtSettings jwtSettings)
        {
            var tokenHandler = new JwtSecurityTokenHandler();
            var key = Encoding.UTF8.GetBytes(jwtSettings.Secret);

            var tokenDescriptor = new SecurityTokenDescriptor
            {
                Subject = new ClaimsIdentity(new Claim[]
                {
                    new Claim(JwtRegisteredClaimNames.Sub, user.Id.ToString()),
                    new Claim(JwtRegisteredClaimNames.Email, user.Email),
                    new Claim(JwtRegisteredClaimNames.Jti, Guid.NewGuid().ToString())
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
        //public async Task<(bool Success, string Message, string? JwtToken, string? RefreshToken)> RefreshTokensAsync(string refreshToken)
        //{
        //    var user = await _repository.GetUserByRefreshTokenAsync();

        //    if (user == null)
        //        return (false, "Refresh token ne postoji.", null, null);

        //    var refreshOk = BCrypt.Net.BCrypt.Verify(refreshToken, user.RefreshToken);

        //    if (!refreshOk)
        //        return (false, "Pogrešan refresh token.", null, null);

        //    if (user.RefreshTokenExpires < DateTime.UtcNow)
        //        return (false, "Refresh token je istekao.", null, null);

        //    var newJwt = GenerateJwtToken(user, _jwtSettings);

        //    var newRefresh = GenerateRefreshToken();
        //    user.RefreshToken = BCrypt.Net.BCrypt.HashPassword(newRefresh);
        //    user.RefreshTokenCreated = DateTime.UtcNow;
        //    user.RefreshTokenExpires = DateTime.UtcNow.AddDays(_jwtSettings.RefreshTokenExpiryDays);

        //    await _repository.UpdateUserAsync(user);

        //    return (true, "OK", newJwt, newRefresh);
        //}

    }
}
