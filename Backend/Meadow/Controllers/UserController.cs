using Meadow.Models;
using Meadow.Models.DTOs;
using Meadow.Services;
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
        //[HttpPost("refresh")]
        //public async Task<IActionResult> Refresh([FromBody] RefreshRequestDto request)
        //{
        //    var result = await _userService.RefreshTokensAsync(request.RefreshToken);

        //    if (!result.Success)
        //        return BadRequest(new { message = result.Message });

        //    return Ok(new
        //    {
        //        jwtToken = result.JwtToken,
        //        refreshToken = result.RefreshToken
        //    });
        //}
    }
}
