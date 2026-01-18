using Meadow.Models.DTOs;

namespace Meadow.Services.ExternalSystems.MLService
{
    public interface IMLService
    {
        Task<string?> ValidateImageAsync(string imageBase64);
        Task<string?> ModerateTextAsync(string text);


        /// <summary>
        /// Generate embeddings for a user when they register or update interests
        /// </summary>
        /// <param name="userId">User ID</param>
        /// <returns>Success status</returns>
        Task<bool> GenerateUserEmbeddingAsync(long userId);

        /// <summary>
        /// Get personalized user recommendations
        /// </summary>
        /// <param name="userId">User requesting recommendations</param>
        /// <param name="filters">Optional filters (city, faculty, gender, etc.)</param>
        /// <param name="limit">Number of recommendations to return (default 20)</param>
        /// <returns>JSON response with recommendations</returns>
        Task<string?> GetRecommendedUsersAsync(long userId, RecommendationFiltersDto? filters = null, int limit = 20);

        /// <summary>
        /// Check if user has embeddings generated
        /// </summary>
        /// <param name="userId">User ID</param>
        /// <returns>Status of user embeddings</returns>
        Task<string?> GetEmbeddingStatusAsync(long userId);
    }
}