using Meadow.Models;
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

        [HttpPost("insertuser")]
        public async Task<IActionResult> InsertNewUser([FromBody] UserInsertRequestDto user)
        {
            try
            {
                var result = await _userService.InsertNewUser(user);

                if (result == null)
                {
                    return BadRequest("Neuspešna registracija (validacija ili DB problem).");
                }
                return Ok(result);
            }
            catch (Exception ex)
            {
              
                return StatusCode(500, $"Server error: {ex.Message}");
            }
        }
        [HttpPost("login")]
        public async Task<IActionResult> Login([FromBody] LoginRequestDto request)
        {
            try
            {
                var result = await _userService.LoginAsync(request);

                if (result == null)
                {
                    
                    return Unauthorized("Pogrešan email ili lozinka.");
                }

                return Ok(result);
            }
            catch (Exception ex)
            {
                return StatusCode(500, $"Server error: {ex.Message}");
            }
        }

    }
}