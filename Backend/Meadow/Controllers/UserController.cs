using Meadow.Models;
using Meadow.Models.DTOs;
using Meadow.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Meadow.Controllers
{
    [Route("api/user")]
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
            var user = await _userService.GetUserByIdAsync(id);
            if (user == null) return NotFound();
            return Ok(user);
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

        /// <summary>
        /// Glavni endpoint za pretragu korisnika sa dinamičkim filterima i paginacijom.
        /// Prima UserSearchRequestDto parametre iz query stringa.
        /// Primer: GET /api/users/search?city=Beograd&studyLevel=OAS1&pageNumber=1
        /// </summary>
        [HttpGet("search")]
        [ProducesResponseType(typeof(PaginationResponse<UserSearchResponseDto>), 200)]
        [ProducesResponseType(400)]
        [ProducesResponseType(500)]
        public async Task<IActionResult> SearchUsers([FromQuery] UserSearchRequestDto searchDto)
        {
            if (searchDto.PageNumber < 1)
            {
                return BadRequest(new { error = "PageNumber mora biti veći ili jednak 1." });
            }
            if (searchDto.PageSize < 1 || searchDto.PageSize > 100)
            {
                return BadRequest(new { error = "PageSize mora biti između 1 i 100." });
            }

            try
            {
                var response = await _userService.SearchUsersAsync(searchDto);
                return Ok(response);
            }
            catch (Exception ex)
            {
                return StatusCode(500, new { error = "Došlo je do interne greške servera prilikom obrade pretrage." });
            }
        }
        
        [HttpPost("insertuser")]
        public async Task<IActionResult> InsertNewUser([FromBody] UserInsertRequestDto user)
        {
            try
            {
                var result = await _userService.InsertNewUserAsync(user);

                if (result == null)
                {
                    return BadRequest("Neuspešna registracija (validacija ili DB problem).");
                }
                return Ok(result);
            }
            catch (Exception ex)
            {
                var errorMsg = ex.InnerException != null
                    ? $"{ex.Message} | Inner: {ex.InnerException.Message}"
                    : ex.Message;

                if (ex.Message == "EMAIL_EXISTS")
                    return Conflict(new { message = "Email već postoji!" });

                return StatusCode(500, $"Server error: {errorMsg}");
            }
        }

        [HttpGet("verify")]
        public async Task<IActionResult> VerifyUser([FromQuery] string token)
        {
            var decodedToken = Uri.UnescapeDataString(token);

            var result = await _userService.MarkUserAsVerifiedAsync(decodedToken);

            string appScheme = "meadowapp";

            if (!result.Success)
            {
                var errorMsg = Uri.EscapeDataString(result.Message);
                return Redirect($"{appScheme}://verify/failed?message={errorMsg}");
            }
            return Redirect($"{appScheme}://verify/success?token={Uri.EscapeDataString(decodedToken)}");
        }

        [HttpPost("exchange-verification-token")]
        public async Task<IActionResult> ExchangeVerificationToken([FromBody] VerifyRequestDto request)
        {
            var decodedToken = Uri.UnescapeDataString(request.Token);

            var result = await _userService.GenerateTokensForVerifiedUserAsync(decodedToken);

            if (!result.Success)
                return BadRequest(new { message = result.Message });

            return Ok(new
            {
                jwtToken = result.JwtToken,
                refreshToken = result.RefreshToken
            });
        }
        [HttpPost("refreshjwt")]
        public async Task<IActionResult> Refresh([FromBody] RefreshRequestDto request)
        {
            var result = await _userService.RefreshTokensAsync(request.RefreshToken);

            if (!result.Success)
                return BadRequest(new { message = result.Message });

            return Ok(new
            {
                jwtToken = result.JwtToken,
                refreshToken = result.RefreshToken
            });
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
        [Authorize]
        [HttpGet("test")]
        public IActionResult TestJwt()
        {
            return Ok(new
            {
                message = "JWT je validan (ili je uspešno refresovan).",
            });
        }
    }
}
