using Meadow.Models.DTOs;

namespace Meadow.Services.ExternalSystems.MLService
{
    public interface IMLService
    {
        Task<string?> ValidateImageAsync(string imageBase64);
        Task<string?> ModerateTextAsync(string text);

        /// <summary>
        /// Analyze image for CV moderation (face detection + NSFW check)
        /// </summary>
        /// <param name="imageFile">Image file to analyze</param>
        /// <returns>ImageModerationResult with status, reason, and scores</returns>
        Task<ImageModerationResult?> AnalyzeImageAsync(IFormFile imageFile);

        /// <summary>
        /// Analyze image for CV moderation (face detection + NSFW check)
        /// </summary>
        /// <param name="imageBytes">Image bytes to analyze</param>
        /// <param name="fileName">Original file name</param>
        /// <returns>ImageModerationResult with status, reason, and scores</returns>
        Task<ImageModerationResult?> AnalyzeImageAsync(byte[] imageBytes, string fileName);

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

    // DTO classes for CV Moderation
    public class ImageModerationResult
    {
        public string Status { get; set; } = "REJECT";
        public string? Reason { get; set; }
        public ModerationScores Scores { get; set; } = new ModerationScores();
        public bool IsApproved => Status == "ACCEPT";
        public string? RejectionMessage => Reason switch
        {
            "FACE" => "Slika mora sadržati tačno jedno jasno vidljivo lice.",
            "NSFW" => "Slika sadrži neprikladan sadržaj.",
            _ => null
        };
    }

    public class ModerationScores
    {
        public int? Faces { get; set; }
        public double? FaceConfidence { get; set; }
        public double? Nsfw { get; set; }
    }
}