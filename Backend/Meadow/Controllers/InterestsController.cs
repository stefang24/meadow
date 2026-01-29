using Meadow.Repositories;
using Microsoft.AspNetCore.Mvc;

[ApiController]
[Route("api/interests")]
public class InterestsController : ControllerBase
{
    private readonly IInterestRepository _interestRepository;

    public InterestsController(IInterestRepository interestRepository)
    {
        _interestRepository = interestRepository;
    }

    [HttpGet]
    public async Task<IActionResult> GetAll()
    {
        var interests = await _interestRepository.GetAllAsync();

        return Ok(interests.Select(i => new
        {
            i.Id,
            i.Name,
            i.Category
        }));
    }
}
