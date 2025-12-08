using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UserService
    {

        private readonly UserRepository _repository;
        private readonly IWebHostEnvironment _webHostEnvironment;

        public UserService(UserRepository repository, IWebHostEnvironment webHostEnvironment) 
        {
            _repository = repository;
            _webHostEnvironment = webHostEnvironment;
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

            if (user.Password != dto.CurrentPassword)
            {
                return "Trenutna šifra je neispravna.";
            }

            if (dto.CurrentPassword == dto.NewPassword)
            {
                return "Nova šifra mora biti različita od stare.";
            }

            user.Password = dto.NewPassword;

            await _repository.SaveChangesAsync();
            return "Uspesno promenjena šifra";
        }

        public async Task<List<Interest>> GetAllInterestsAsync()
        {
            return await _repository.GetAllInterestsAsync();
        }

        public async Task<string> UpdateInterestsAsync(UpdateInterestDto dto)
        {
            return await _repository.UpdateInterestsAsync(dto);
        }
    }
}