using Meadow.Services;
using Microsoft.AspNetCore.Mvc;

namespace Meadow.Controllers
{
    [Route("api/faculty/")]
    [ApiController]
    public class FacultyController : ControllerBase
    {
        private readonly FacultyService _facultyService;

        public FacultyController(FacultyService facultyService)
        {
            _facultyService = facultyService;
        }

        [HttpGet]
        public async Task<IActionResult> GetAllFaculties()
        {
            return Ok(await _facultyService.GetAllFacultiesAsync());
        }

        [HttpGet("study-programs")]
        public async Task<IActionResult> GetFacultyStudyProgramsAsync()
        {
            return Ok(await _facultyService.GetFacultyStudyProgramsAsync());
        }

        [HttpGet("by-university/{universityId}")]
        public async Task<IActionResult> GetFacultiesByUniversity(long universityId)
        {
            var faculties = await _facultyService.GetFacultiesByUniversityIdAsync(universityId);
            return Ok(faculties);
        }
        

    }
}