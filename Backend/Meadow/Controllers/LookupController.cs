using Meadow.Models.DTOs;
using Meadow.Services;
using Microsoft.AspNetCore.Mvc;
using Meadow.Context;
using Microsoft.EntityFrameworkCore;
using Polly;

[Route("api/lookup")]
[ApiController]
public class LookupController : ControllerBase
{
    private readonly ILookupService _lookupService;
    private readonly MeadowDbContext _context;

    public LookupController(ILookupService lookupService, MeadowDbContext context)
    {
        _lookupService = lookupService;
        _context = context;
    }

    /// <summary>
    /// Dohvata listu svih Univerziteta (Id i Name).
    /// GET /api/lookup/universities
    /// </summary>
    [HttpGet("universities")]
    [ProducesResponseType(typeof(List<LookupDto>), 200)]
    [ProducesResponseType(500)]
    public async Task<IActionResult> GetUniversities()
    {
        try
        {
            var universities = await _lookupService.GetUniversitiesAsync();
            return Ok(universities);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching universities: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja liste univerziteta.");
        }
    }

    /// <summary>
    /// Dohvata listu svih Fakulteta (Id i Name).
    /// GET /api/lookup/faculties
    /// </summary>
    [HttpGet("faculties")]
    [ProducesResponseType(typeof(List<LookupDto>), 200)]
    [ProducesResponseType(500)]
    public async Task<IActionResult> GetFaculties()
    {
        try
        {
            var faculties = await _lookupService.GetFacultiesAsync();
            return Ok(faculties);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching faculties: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja liste fakulteta.");
        }
    }

    /// <summary>
    /// Dohvata listu svih Interesovanja (Id, Name i Category).
    /// GET /api/lookup/interests
    /// </summary>
    [HttpGet("interests")]
    [ProducesResponseType(typeof(PaginationResponse<InterestLookupDto>), 200)]
    [ProducesResponseType(500)]
    public async Task<IActionResult> GetInterests([FromQuery] InterestSearchRequestDto request)
    {
        try
        {
            var interestsResponse = await _lookupService.GetInterestsAsync(request);
            return Ok(interestsResponse);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching interests: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja liste interesovanja.");
        }
    }

    /// <summary>
    /// Dohvata listu jedinstvenih gradova.
    /// GET /api/lookup/cities
    /// </summary>
    [HttpGet("cities")]
    [ProducesResponseType(typeof(List<string>), 200)]
    [ProducesResponseType(500)]
    public async Task<IActionResult> GetCities()
    {
        try
        {
            var cities = await _lookupService.GetCitiesAsync();
            return Ok(cities);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching cities: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja liste gradova.");
        }
    }

    /// <summary>
    /// Dohvata fiksnu listu nivoa studija.
    /// GET /api/lookup/studylevels
    /// </summary>
    [HttpGet("studylevels")]
    [ProducesResponseType(typeof(List<string>), 200)]
    public IActionResult GetStudyLevels()
    {
        try
        {
            var levels = _lookupService.GetStudyLevels();
            return Ok(levels);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching study levels: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja nivoa studija.");
        }
    }

    /// <summary>
    /// Dohvata fiksnu listu polova.
    /// GET /api/lookup/genders
    /// </summary>
    [HttpGet("genders")]
    [ProducesResponseType(typeof(List<string>), 200)]
    public IActionResult GetGenders()
    {
        try
        {
            var genders = _lookupService.GetGenders();
            return Ok(genders);
        }
        catch (Exception ex)
        {
            Console.WriteLine($"Error fetching genders: {ex.Message}");
            return StatusCode(500, "Došlo je do greške prilikom dohvatanja polova.");
        }
    }
        

    [HttpGet("activity-types")]
    public async Task<IActionResult> GetActivityTypes()
    {
        try
        {
            var data = await _context.ActivityTypes
                .Select(a => new LookupDto
                {
                    Id = a.Id,
                    Name = a.Name
                })
                .ToListAsync();

            return Ok(data);
        }
        catch (Exception ex)
        {
            return StatusCode(500, "Greška pri dohvatanju tipova aktivnosti.");
        }
    }

}