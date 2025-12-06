using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UserService
    {

        private readonly UserRepository _repository;

        public UserService(UserRepository repository) 
        {
            _repository = repository;
        }
        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }

        public async Task<User?> GetUserByIdAsync(long id)
        {
            return await _repository.GetUserByIdAsync(id);
        }
    }
}