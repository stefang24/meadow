using Meadow.Models.DTOs;
using Meadow.Services;
using Microsoft.AspNetCore.Mvc;

namespace Meadow.Controllers
{
    [Route("api/user/")]
    [ApiController]
    public class UserController : ControllerBase
    {
        private readonly UserService _userService;

        public UserController(UserService userService)
        {
            _userService = userService;
        }

        [HttpGet]
        public async Task<IActionResult> GetAllUsers()
        {
            return Ok(await _userService.GetAllUsersAsync());
        }

        [HttpGet("{id}")]
        public async Task<IActionResult> GetUserById(long id)
        {
            return Ok(await _userService.GetUserByIdAsync(id));
        }

        [HttpPost("update-profile")]
        public async Task<IActionResult> UpdateProfile([FromBody] UserProfileDto dto)
        {
            return Ok(await _userService.UpdateProfileAsync(dto));
        }

        [HttpPost("upload-image/{userId}")]
        public async Task<IActionResult> UploadProfileImage(long userId, IFormFile file)
        {
            if (file == null || file.Length == 0)
            {
                return BadRequest("Nije poslat fajl.");
            }

            return Ok(await _userService.UploadProfilePictureAsync(userId, file));
        }

        [HttpPut("change-password")]
        public async Task<IActionResult> ChangePassword([FromBody] ChangePasswordDto dto)
        {
            if (dto == null || string.IsNullOrEmpty(dto.NewPassword))
            {
                return BadRequest("Podaci za promenu šifre su neispravni.");
            }

            return Ok(await _userService.ChangePasswordAsync(dto));
        }

        [HttpGet("all-interests")]
        public async Task<IActionResult> GetAllInterests()
        {
            return Ok(await _userService.GetAllInterestsAsync());
        }

        [HttpPut("update-interests")]
        public async Task<IActionResult> UpdateInterests([FromBody] UpdateInterestDto dto)
        {
            return Ok(await _userService.UpdateInterestsAsync(dto));
        }
        //public  async Task<IActionResult> InsertNewUser()
    }
}