using Meadow.Common.Helpers.JsonHelper;
using Meadow.Models.DummyModels;
using Meadow.Services.ExternalSystems.MLService;
using Microsoft.AspNetCore.Mvc;
using System.Text.Json;

namespace Meadow.Controllers
{
    [ApiController]
    [Route("api/ml-service")]
    public class MLServiceController : ControllerBase
    {
        private readonly IMLService _mlService;

        public MLServiceController(IMLService mlService)
        {
            _mlService = mlService;
        }

        [HttpPost("recommend/users")]
        public async Task<IActionResult> GetRecommendedUsers()
        {
            var result = await _mlService.GetRecommendedUsersAsync();
            if (result == null) return StatusCode(503, "Python ML service not available.");
            var jsonObject = JsonHelper.Deserialize<object>(result);
            return Ok(jsonObject);
        }

        [HttpPost("cv/validate-image")]
        public async Task<IActionResult> ValidateImage([FromBody] ImageRequest request)
        {
            if (string.IsNullOrEmpty(request.ImageBase64))
                return BadRequest("ImageBase64 is required.");

            var result = await _mlService.ValidateImageAsync(request.ImageBase64);
            if (result == null) return StatusCode(503, "Python ML service not available.");
            var jsonObject = JsonHelper.Deserialize<object>(result);
            return Ok(jsonObject);
        }

        [HttpPost("moderation/text")]
        public async Task<IActionResult> ModerateText([FromBody] TextRequest request)
        {
            if (string.IsNullOrEmpty(request.Text))
                return BadRequest("Text is required.");

            var result = await _mlService.ModerateTextAsync(request.Text);
            if (result == null) return StatusCode(503, "Python ML service not available.");
            var jsonObject = JsonHelper.Deserialize<object>(result);
            return Ok(jsonObject);
        }
    }
}
