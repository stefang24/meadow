using Meadow.Common.ConfigProvider;
using Meadow.Common.ExternalHttpClient;
using Meadow.Common.Helpers.JsonHelper;
using Meadow.Models.DTOs;
using System.Text.Json;

namespace Meadow.Services.ExternalSystems.MLService
{
    public class MLService : IMLService
    {
        private static readonly HttpClient _httpClient = new HttpClient();

        public MLService()
        {
        }

        // === CV MODERATION METHODS ===

        public async Task<ImageModerationResult?> AnalyzeImageAsync(IFormFile imageFile)
        {
            if (imageFile == null || imageFile.Length == 0)
            {
                Console.WriteLine("[MLService] Image file is empty or null");
                return null;
            }

            using var memoryStream = new MemoryStream();
            await imageFile.CopyToAsync(memoryStream);
            var imageBytes = memoryStream.ToArray();

            return await AnalyzeImageAsync(imageBytes, imageFile.FileName);
        }

        public async Task<ImageModerationResult?> AnalyzeImageAsync(byte[] imageBytes, string fileName)
        {
            try
            {
                var url = $"{ConfigProvider.MLServiceBaseUrl}/api/cv/analyze-image";

                Console.WriteLine($"[MLService] Analyzing image: {fileName} ({imageBytes.Length} bytes)");

                // Create multipart form data content
                using var content = new MultipartFormDataContent();
                var imageContent = new ByteArrayContent(imageBytes);

                // Set Content-Type based on file extension
                var extension = Path.GetExtension(fileName).ToLowerInvariant();
                var contentType = extension switch
                {
                    ".jpg" or ".jpeg" => "image/jpeg",
                    ".png" => "image/png",
                    ".webp" => "image/webp",
                    _ => "image/jpeg"
                };

                imageContent.Headers.ContentType = new System.Net.Http.Headers.MediaTypeHeaderValue(contentType);
                content.Add(imageContent, "file", fileName);

                // Send request using regular HttpClient (ExternalHttpClient ne podržava multipart/form-data)
                var response = await _httpClient.PostAsync(url, content);

                if (!response.IsSuccessStatusCode)
                {
                    var errorContent = await response.Content.ReadAsStringAsync();
                    Console.WriteLine($"[MLService] CV moderation API error: {response.StatusCode} - {errorContent}");
                    return null;
                }

                var jsonResponse = await response.Content.ReadAsStringAsync();
                Console.WriteLine($"[MLService] CV moderation response: {jsonResponse}");

                var result = JsonSerializer.Deserialize<ImageModerationApiResponse>(jsonResponse,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true });

                if (result == null)
                {
                    Console.WriteLine("[MLService] Failed to deserialize CV moderation response");
                    return null;
                }

                Console.WriteLine($"[MLService] CV Analysis Result - Status: {result.Status}, Reason: {result.Reason}");

                return new ImageModerationResult
                {
                    Status = result.Status,
                    Reason = result.Reason,
                    Scores = new ModerationScores
                    {
                        Faces = result.Scores?.Faces,
                        FaceConfidence = result.Scores?.FaceConfidence,
                        Nsfw = result.Scores?.Nsfw
                    }
                };
            }
            catch (HttpRequestException ex)
            {
                Console.WriteLine($"[MLService] HTTP error in CV moderation: {ex.Message}");
                return null;
            }
            catch (TaskCanceledException ex)
            {
                Console.WriteLine($"[MLService] Timeout in CV moderation: {ex.Message}");
                return null;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLService] Unexpected error in CV moderation: {ex.Message}");
                return null;
            }
        }

        // === EXISTING METHODS ===

        public async Task<string?> ValidateImageAsync(string imageBase64)
        {
            var url = $"{ConfigProvider.MLServiceBaseUrl}{ConfigProvider.ValidateImageEndpoint}";
            var body = $"{{\"imageBase64\":\"{imageBase64}\"}}";

            var response = await ExternalHttpClient.SendAsync(HttpMethod.Post, url, body, ConfigProvider.ContentType);
            if (response == null) return null;

            return await response.Content.ReadAsStringAsync();
        }

        public async Task<string?> ModerateTextAsync(string text)
        {
            var url = $"{ConfigProvider.MLServiceBaseUrl}{ConfigProvider.ModerateTextEndpoint}";
            var body = $"{{\"text\":\"{text}\"}}";

            var response = await ExternalHttpClient.SendAsync(HttpMethod.Post, url, body, ConfigProvider.ContentType);
            if (response == null) return null;

            return await response.Content.ReadAsStringAsync();
        }

        // === RECOMMENDATION SYSTEM METHODS ===

        public async Task<bool> GenerateUserEmbeddingAsync(long userId)
        {
            try
            {
                var url = $"{ConfigProvider.MLServiceBaseUrl}/api/embeddings/generate/{userId}";

                var response = await ExternalHttpClient.SendAsync(HttpMethod.Post, url);

                if (response == null || !response.IsSuccessStatusCode)
                {
                    Console.WriteLine($"[MLService] Failed to generate embedding for user {userId}. Status: {response?.StatusCode}");
                    return false;
                }

                var result = await response.Content.ReadAsStringAsync();
                Console.WriteLine($"[MLService] Successfully generated embedding for user {userId}");

                return true;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLService] Error generating embedding for user {userId}: {ex.Message}");
                return false;
            }
        }

        public async Task<string?> GetRecommendedUsersAsync(long userId, RecommendationFiltersDto? filters = null, int limit = 20)
        {
            try
            {
                var url = $"{ConfigProvider.MLServiceBaseUrl}/api/recommend/users";

                // Build request body matching Python service expected format
                var requestBody = new
                {
                    user_id = userId,
                    filters = filters != null ? new
                    {
                        city = filters.City,
                        faculty = filters.Faculty,
                        gender = filters.Gender,
                        study_level = filters.StudyLevel,
                        min_study_year = filters.MinStudyYear,
                        max_study_year = filters.MaxStudyYear
                    } : null,
                    limit = limit
                };

                var body = JsonHelper.Serialize(requestBody);

                var response = await ExternalHttpClient.SendAsync(HttpMethod.Post, url, body, ConfigProvider.ContentType);

                if (response == null)
                {
                    Console.WriteLine($"[MLService] Failed to get recommendations for user {userId}. No response.");
                    return null;
                }

                if (!response.IsSuccessStatusCode)
                {
                    var errorContent = await response.Content.ReadAsStringAsync();
                    Console.WriteLine($"[MLService] Failed to get recommendations for user {userId}. Status: {response.StatusCode}, Error: {errorContent}");
                    return null;
                }

                var result = await response.Content.ReadAsStringAsync();
                return result;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLService] Error getting recommendations for user {userId}: {ex.Message}");
                return null;
            }
        }

        public async Task<string?> GetEmbeddingStatusAsync(long userId)
        {
            try
            {
                var baseUrl = ConfigProvider.MLServiceBaseUrl;
                var url = $"{baseUrl}/api/embeddings/status/{userId}";

                Console.WriteLine($"[MLService] ========================================");
                Console.WriteLine($"[MLService] 🔍 Checking embedding status for user {userId}");
                Console.WriteLine($"[MLService] 📍 Base URL: {baseUrl}");
                Console.WriteLine($"[MLService] 🌐 Full URL: {url}");
                Console.WriteLine($"[MLService] ========================================");

                var response = await ExternalHttpClient.SendAsync(HttpMethod.Get, url);

                if (response == null)
                {
                    Console.WriteLine($"[MLService] ❌ Response is NULL - ExternalHttpClient returned null");
                    return null;
                }

                Console.WriteLine($"[MLService] 📊 HTTP Status Code: {response.StatusCode}");
                Console.WriteLine($"[MLService] 📊 Status: {(response.IsSuccessStatusCode ? "SUCCESS" : "FAILED")}");

                if (!response.IsSuccessStatusCode)
                {
                    var errorBody = await response.Content.ReadAsStringAsync();
                    Console.WriteLine($"[MLService] ❌ Error Response Body: {errorBody}");
                    return null;
                }

                var content = await response.Content.ReadAsStringAsync();
                Console.WriteLine($"[MLService] ✅ Success Response Body: {content}");
                Console.WriteLine($"[MLService] ========================================");

                return content;
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[MLService] ========================================");
                Console.WriteLine($"[MLService] 💥 EXCEPTION in GetEmbeddingStatusAsync");
                Console.WriteLine($"[MLService] Exception Type: {ex.GetType().Name}");
                Console.WriteLine($"[MLService] Exception Message: {ex.Message}");
                Console.WriteLine($"[MLService] Stack Trace: {ex.StackTrace}");
                Console.WriteLine($"[MLService] ========================================");
                return null;
            }
        }

        // DTO for deserializing CV moderation response
        private class ImageModerationApiResponse
        {
            public string Status { get; set; } = "REJECT";
            public string? Reason { get; set; }
            public ApiScores? Scores { get; set; }
        }

        private class ApiScores
        {
            public int? Faces { get; set; }
            public double? FaceConfidence { get; set; }
            public double? Nsfw { get; set; }
        }
    }
}