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
    }
}