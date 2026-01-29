using Meadow.Common.Helpers.JsonHelper;
using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Models.DummyModels;
using Meadow.Services.ExternalSystems.MLService;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace Meadow.Controllers
{
    [ApiController]
    [Route("api/ml-service")]
    public class MLServiceController : ControllerBase
    {
        private readonly IMLService _mlService;
        private readonly MeadowDbContext _context;

        public MLServiceController(IMLService mlService, MeadowDbContext context)
        {
            _mlService = mlService;
            _context = context;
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

        private long GetUserId()
        {
            var userIdClaim = User.FindFirst("userId")?.Value
                ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }

        /// <summary>
        /// Get personalized user recommendations
        /// </summary>
        [HttpPost("recommend/users")]
        [Authorize]
        public async Task<IActionResult> GetRecommendedUsers([FromBody] RecommendUsersRequestDto request)
        {
            try
            {
                // Get user ID from JWT token
                var userIdClaim = User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                if (string.IsNullOrEmpty(userIdClaim))
                {
                    return Unauthorized(new { message = "User ID not found in token" });
                }

                var userId = long.Parse(userIdClaim);

                // ✅ GET BLOCKED USER IDS
                var blockedUserIds = await _context.UserBlocks
                    .Where(b => b.BlockerId == userId || b.BlockedId == userId)
                    .Select(b => b.BlockerId == userId ? b.BlockedId : b.BlockerId)
                    .Distinct()
                    .ToListAsync();

                // Override request userId with authenticated user (security)
                request.UserId = userId;

                // Validate limit
                if (request.Limit <= 0 || request.Limit > 50)
                {
                    request.Limit = 20;
                }

                // Call Python ML service
                var result = await _mlService.GetRecommendedUsersAsync(
                    request.UserId,
                    request.Filters,
                    request.Limit
                );

                if (result == null)
                {
                    return StatusCode(503, new { message = "Recommendation service temporarily unavailable" });
                }

                // Deserialize and return typed response
                var response = JsonHelper.Deserialize<RecommendUsersResponseDto>(result);

                if (response == null)
                {
                    return StatusCode(500, new { message = "Failed to parse recommendation response" });
                }

                var filteredRecommendations = response.Recommendations
                    .Where(r => !blockedUserIds.Contains(r.Id))
                    .ToList();

                response.Recommendations = filteredRecommendations;

                result = JsonHelper.Serialize<RecommendUsersResponseDto>(response);

                return Content(result, "application/json");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLServiceController] Error getting recommendations: {ex.Message}");
                return StatusCode(500, new { message = "Internal server error", details = ex.Message });
            }
        }

        /// <summary>
        /// Get embedding status for current user
        /// </summary>
        [HttpGet("embeddings/status")]
        [Authorize]
        public async Task<IActionResult> GetEmbeddingStatus()
        {
            try
            {
                var userIdClaim = User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                if (string.IsNullOrEmpty(userIdClaim))
                {
                    return Unauthorized(new { message = "User ID not found in token" });
                }

                var userId = long.Parse(userIdClaim);

                var result = await _mlService.GetEmbeddingStatusAsync(userId);

                if (result == null)
                {
                    return StatusCode(503, new { message = "Embedding service temporarily unavailable" });
                }

                return Content(result, "application/json");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLServiceController] Error getting embedding status: {ex.Message}");
                return StatusCode(500, new { message = "Internal server error" });
            }
        }

        /// <summary>
        /// Manually trigger embedding generation for current user
        /// </summary>
        [HttpPost("embeddings/generate")]
        [Authorize]
        public async Task<IActionResult> GenerateEmbedding()
        {
            try
            {
                var userIdClaim = User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                if (string.IsNullOrEmpty(userIdClaim))
                {
                    return Unauthorized(new { message = "User ID not found in token" });
                }

                var userId = long.Parse(userIdClaim);

                var success = await _mlService.GenerateUserEmbeddingAsync(userId);

                if (!success)
                {
                    return StatusCode(503, new { message = "Failed to generate embeddings" });
                }

                return Ok(new { message = "Embeddings generated successfully", userId });
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLServiceController] Error generating embedding: {ex.Message}");
                return StatusCode(500, new { message = "Internal server error" });
            }
        }
    }
}