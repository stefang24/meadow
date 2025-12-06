using MapsterMapper;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UserService
    {

        private readonly UserRepository _repository;
        private readonly IMapper _mapper;
        public UserService(UserRepository repository, IMapper mapper) 
        {
            _repository = repository;
            _mapper = mapper;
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
            //var exists = await _repository.EmailExistsAsync(user.Email);
            //if (exists)
            //    throw new Exception("EMAIL_EXISTS");


            var userEntity= _mapper.Map<User>(user);

            var insertedUser=await _repository.InsertUserAsync(userEntity);

            if (insertedUser != null)
            {
                return _mapper.Map<UserResponseDto>(insertedUser);
            }
            return null;
        }
    }
}