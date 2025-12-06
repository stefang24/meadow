using MapsterMapper;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
using System.Security.Cryptography;

namespace Meadow.Services
{
    public class UserService
    {

        private readonly UserRepository _repository;
        private readonly IMapper _mapper;
        private readonly IEmailService _emailService;
        public UserService(UserRepository repository, IMapper mapper, IEmailService emailService) 
        {
            _repository = repository;
            _mapper = mapper;
            _emailService = emailService;
        }
        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }

        public async Task<User?> GetUserByIdAsync(long id)
        {
            return await _repository.GetUserByIdAsync(id);
        }

        public async Task<UserResponseDto?> InsertNewUser(UserInsertRequestDto user)
        {
            var exists = await _repository.EmailExistsAsync(user.Email);
            if (exists)
                throw new Exception("EMAIL_EXISTS");

            var userEntity= _mapper.Map<User>(user);
            var hashedPassword = BCrypt.Net.BCrypt.HashPassword(userEntity.Password);
            userEntity.Password = hashedPassword;
            userEntity.VerificationToken= Convert.ToBase64String(RandomNumberGenerator.GetBytes(64));
            userEntity.VerificationTokenExpires = DateTime.UtcNow.AddMinutes(2);

            var insertedUser =await _repository.InsertUserAsync(userEntity);

            if (insertedUser != null)
            {
                var verifyUrl = $"http://localhost:5001/api/auth/verify?token={userEntity.VerificationToken}";
                await _emailService.SendVerificationEmail(
                recipientEmail: userEntity.Email,
                verificationUrl: verifyUrl
                );
                return _mapper.Map<UserResponseDto>(insertedUser);
            }
            return null;
        }
    }
}