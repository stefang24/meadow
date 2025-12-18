using Meadow.Services;
using Microsoft.AspNetCore.Mvc;

namespace Meadow.Controllers
{
    [Route("api/university/")]
    [ApiController]
    public class UniversityController : ControllerBase
    {
        private readonly UniversityService _universityService;

        public UniversityController(UniversityService universityService)
        {
            _universityService = universityService;
        }

        [HttpGet]
        public async Task<IActionResult> GetAllUniversities()
        {
            return Ok(await _universityService.GetAllUniversitiesAsync());
        }
    }
}