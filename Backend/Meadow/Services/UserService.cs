using Meadow.Models;
using Meadow.Repositories;
using Microsoft.EntityFrameworkCore;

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
    }
}
