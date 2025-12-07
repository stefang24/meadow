using Meadow.Models;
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

        public async Task<UserProfileDto?> GetUserByIdAsync(long id)
        {
            var user =  await _repository.GetUserByIdAsync(id);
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
                UserInterests = user.UserInterests
            };
            return userDto;
        }
        public async Task<String> UpdateProfileAsync(UserProfileDto dto)
        {
            return await _repository.UpdateProfileAsync(dto);
        }
    }
}