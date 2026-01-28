using Meadow.Models;
using Meadow.Models.DTOs;
using Meadow.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using System.Security.Claims;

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

        private long GetUserId()
        {
            var userIdClaim = User.FindFirst("userId")?.Value
                           ?? User.FindFirst("sub")?.Value
                           ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;

            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }

        [Authorize]
        [HttpGet]
        public async Task<IActionResult> GetAllUsers()
        {
            return Ok(await _userService.GetAllUsersAsync());
        }

        [Authorize]
        [HttpGet("{id}")]
        public async Task<IActionResult> GetUserById(long id)
        {
            var user = await _userService.GetUserByIdAsync(id);
            if (user == null) return NotFound();
            return Ok(user);
        }

        [Authorize]
        [HttpPost("update-profile")]
        public async Task<IActionResult> UpdateProfile([FromBody] UserProfileDto dto)
        {
            return Ok(await _userService.UpdateProfileAsync(dto));
        }

        [Authorize]
        [HttpPost("upload-image/{userId}")]
        public async Task<IActionResult> UploadProfileImage(long userId, IFormFile file)
        {
            if (file == null || file.Length == 0)
            {
                return BadRequest("Nije poslat fajl.");
            }
            var (ker, zer) = await _userService.UploadProfilePictureAsync(userId, file);
            
            if(ker)
            {
                return Ok(zer);
            }
            else
            {
                return BadRequest(zer);
            }
        }

        [Authorize]
        [HttpPut("change-password")]
        public async Task<IActionResult> ChangePassword([FromBody] ChangePasswordDto dto)
        {
            if (dto == null || string.IsNullOrEmpty(dto.NewPassword))
            {
                return BadRequest(new { success = false, message = "Podaci za promenu šifre su neispravni." });
            }

            var result = await _userService.ChangePasswordAsync(dto);

            if (!result.Success)
            {
                return BadRequest(new { success = false, message = result.Message });
            }

            return Ok(new { success = true, message = result.Message });
        }

        [Authorize]
        [HttpGet("all-interests")]
        public async Task<IActionResult> GetAllInterests()
        {
            return Ok(await _userService.GetAllInterestsAsync());
        }

        [Authorize]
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
        [Authorize]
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
                var userId = GetUserId();


                var response = await _userService.SearchUsersAsync(searchDto, userId);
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
                    return BadRequest(new { message = "Neuspešna registracija (validacija ili DB problem)." });
                }

                return Ok(new
                {
                    message = "Registracija uspešna! Proverite email za verifikaciju.",
                    id = result.Id
                });
            }
            catch (Exception ex)
            {
                var errorMsg = ex.InnerException != null
                    ? $"{ex.Message} | Inner: {ex.InnerException.Message}"
                    : ex.Message;

                if (ex.Message == "EMAIL_EXISTS")
                {
                    return Conflict(new
                    {
                        message = "Ovaj email je već registrovan i verifikovan. Molimo prijavite se ili resetujte lozinku.",
                        action = "LOGIN_OR_RESET"
                    });
                }

                return StatusCode(500, new { message = $"Server error: {errorMsg}" });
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

        [Authorize]
        [HttpPost("academic-details")]
        [Consumes("multipart/form-data")]
        public async Task<IActionResult> SubmitAcademicDetails([FromForm] UserAcademicDetailsRequestDto request)
        {
            try
            {
                var userIdClaim = User.FindFirst(System.Security.Claims.ClaimTypes.NameIdentifier)
                                  ?? User.FindFirst("sub");

                if (userIdClaim == null || !long.TryParse(userIdClaim.Value, out var userId))
                {
                    return Unauthorized(new { message = "Nije moguće identifikovati korisnika." });
                }

                if (string.IsNullOrWhiteSpace(request.FirstName) || string.IsNullOrWhiteSpace(request.LastName))
                {
                    return BadRequest(new { message = "Ime i prezime su obavezni." });
                }

                if (string.IsNullOrWhiteSpace(request.City) || string.IsNullOrWhiteSpace(request.Gender) || string.IsNullOrWhiteSpace(request.StudyLevel))
                {
                    return BadRequest(new { message = "Grad, pol i nivo studija su obavezni." });
                }

                if (request.Image == null || request.Image.Length == 0)
                {
                    return BadRequest(new { message = "Profilna slika je obavezna." });
                }

                if (request.Image.Length > 10 * 1024 * 1024)
                {
                    return BadRequest(new { message = "Slika ne sme biti veća od 10MB." });
                }

                var allowedExtensions = new[] { ".jpg", ".jpeg", ".png", ".gif", ".webp" };
                var fileExtension = Path.GetExtension(request.Image.FileName).ToLowerInvariant();
                if (!allowedExtensions.Contains(fileExtension))
                {
                    return BadRequest(new { message = "Dozvoljen je samo JPG, PNG, GIF ili WEBP format." });
                }

                var result = await _userService.SubmitAcademicDetailsAsync(
                    userId,
                    request.FirstName,
                    request.LastName,
                    request.City,
                    request.Gender,
                    request.StudyLevel,
                    request.UniversityId,
                    request.FacultyId,
                    request.ProgramId,
                    request.Image
                );

                if (!result.Success)
                {
                    return BadRequest(new { message = result.Message });
                }

                var newTokens = await _userService.GenerateTokensAfterProfileUpdateAsync(userId);

                if (!newTokens.Success)
                {
                    return StatusCode(500, new { message = "Podaci sačuvani, ali greška pri generisanju tokena." });
                }

                return Ok(new
                {
                    message = "Akademski podaci uspešno sačuvani.",
                    profileImageUrl = result.ProfileImageUrl,
                    jwtToken = newTokens.JwtToken,
                    refreshToken = newTokens.RefreshToken
                });
            }
            catch (Exception ex)
            {
                return StatusCode(500, new { message = $"Server greška: {ex.Message}" });
            }
        }
        //[HttpGet("generate-hash/{password}")]
        //public IActionResult GenerateHash(string password)
        //{
        //    var hash = BCrypt.Net.BCrypt.HashPassword(password);
        //    var verify = BCrypt.Net.BCrypt.Verify(password, hash);

        //    return Ok(new
        //    {
        //        password = password,
        //        hash = hash,
        //        verifyWorks = verify
        //    });
        //}

        [HttpPost("forgot-password")]
        public async Task<IActionResult> ForgotPassword([FromBody] ForgotPasswordRequestDto dto)
        {
            var result = await _userService.ForgotPasswordAsync(dto.Email);
            return Ok(new { message = result.Message });
        }

        [HttpGet("reset-password-redirect")]
        public IActionResult ResetPasswordRedirect([FromQuery] string token)
        {
            string appScheme = "meadowapp";

            if (string.IsNullOrEmpty(token))
            {
                Console.WriteLine(" Reset password redirect - token je prazan");
                var errorMsg = Uri.EscapeDataString("Neispravan token za resetovanje lozinke.");
                return Redirect($"{appScheme}://reset-password/failed?message={errorMsg}");
            }

            Console.WriteLine($" Reset password redirect - token primljen (dužina: {token.Length})");


            var escapedToken = Uri.EscapeDataString(token);

            var deepLink = $"{appScheme}://reset-password/confirm?token={escapedToken}";
            Console.WriteLine($" Redirecting to: {deepLink}");

            return Redirect(deepLink);
        }


        [HttpPost("reset-password")]
        public async Task<IActionResult> ResetPassword([FromBody] ResetPasswordRequestDto dto)
        {
            if (string.IsNullOrWhiteSpace(dto.Token) || string.IsNullOrWhiteSpace(dto.NewPassword))
            {
                return BadRequest(new { message = "Neispravan zahtev." });
            }

            Console.WriteLine($" Reset password request - token length: {dto.Token.Length}");

            var decodedToken = Uri.UnescapeDataString(dto.Token);

            var result = await _userService.ResetPasswordAsync(decodedToken, dto.NewPassword);

            if (!result.Success)
            {
                Console.WriteLine($" Reset password failed: {result.Message}");
                return BadRequest(new { message = result.Message });
            }

            Console.WriteLine(" Password reset successful");
            return Ok(new { message = result.Message });
        }

        //asds
        [Authorize]
        [HttpPost("update-location")]
        [ProducesResponseType(typeof(LocationUpdateResponseDto), 200)]
        [ProducesResponseType(401)]
        [ProducesResponseType(400)]
        public async Task<IActionResult> UpdateUserLocation([FromBody] LocationUpdateRequestDto request)
        {
            try
            {
                var userIdClaim = User.FindFirst(System.Security.Claims.ClaimTypes.NameIdentifier)
                                  ?? User.FindFirst("sub");

                if (userIdClaim == null || !long.TryParse(userIdClaim.Value, out var userId))
                {
                    return Unauthorized(new { message = "Nije moguće identifikovati korisnika." });
                }
                if (request.Latitude < -90 || request.Latitude > 90)
                {
                    return BadRequest(new { message = "Latitude mora biti između -90 i 90." });
                }

                if (request.Longitude < -180 || request.Longitude > 180)
                {
                    return BadRequest(new { message = "Longitude mora biti između -180 i 180." });
                }

                if (request.Timestamp <= 0)
                {
                    return BadRequest(new { message = "Timestamp mora biti validan." });
                }
                var response = await _userService.UpdateUserLocationAsync(userId, request);

                if (!response.Success)
                {
                    return BadRequest(response);
                }

                return Ok(response);
            }
            catch (Exception ex)
            {
                return StatusCode(500, new { message = $"Server greška: {ex.Message}" });
            }
        }
        [Authorize]
        [HttpGet("nearby")]
        [ProducesResponseType(typeof(NearbyUsersResponseDto), 200)]
        [ProducesResponseType(401)]
        [ProducesResponseType(400)]
        [ProducesResponseType(500)]
        public async Task<IActionResult> GetNearbyUsers([FromQuery] NearbyUsersFilterDto? filters)
        {
            try
            {
                var userIdClaim = User.FindFirst(System.Security.Claims.ClaimTypes.NameIdentifier)
                                  ?? User.FindFirst("sub");

                if (userIdClaim == null || !long.TryParse(userIdClaim.Value, out var userId))
                {
                    return Unauthorized(new { message = "Nije moguće identifikovati korisnika." });
                }

                var response = await _userService.GetNearbyUsersAsync(userId, filters);

                if (!response.Success)
                {
                    return BadRequest(response);
                }

                return Ok(response);
            }
            catch (Exception ex)
            {
                return StatusCode(500, new
                {
                    success = false,
                    message = $"Server greška: {ex.Message}",
                    users = new List<NearbyUserDto>(),
                    totalCount = 0
                });
            }
        }
    }
}