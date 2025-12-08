using Meadow.Services;
using Microsoft.AspNetCore.Mvc;

namespace Meadow.Controllers
{
    [Route("api/program/")]
    [ApiController]
    public class StudyProgramController : ControllerBase
    {
        private readonly StudyProgramService _programService;

        public StudyProgramController(StudyProgramService programService)
        {
            _programService = programService;
        }

        [HttpGet]
        public async Task<IActionResult> GetAllPrograms()
        {
            return Ok(await _programService.GetAllProgramsAsync());
        }
    }
}