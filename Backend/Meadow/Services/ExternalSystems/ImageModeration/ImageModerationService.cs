using System.Net.Http.Headers;
using System.Text.Json;

namespace Meadow.Services.ExternalSystems.ImageModeration
{
    public class ImageModerationService : IImageModerationService
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<ImageModerationService> _logger;
        private readonly string _baseUrl;

        public ImageModerationService(
            HttpClient httpClient,
            IConfiguration configuration,
            ILogger<ImageModerationService> logger)
        {
            _httpClient = httpClient;
            _logger = logger;
            _baseUrl = configuration["ImageModeration:BaseUrl"] ?? "http://localhost:8000";
            _httpClient.BaseAddress = new Uri(_baseUrl);
            _httpClient.Timeout = TimeSpan.FromSeconds(30);
        }

        public async Task<ImageModerationResult> AnalyzeImageAsync(IFormFile imageFile)
        {
            if (imageFile == null || imageFile.Length == 0)
            {
                throw new ArgumentException("Image file is empty or null", nameof(imageFile));
            }

            using var memoryStream = new MemoryStream();
            await imageFile.CopyToAsync(memoryStream);
            var imageBytes = memoryStream.ToArray();

            return await AnalyzeImageAsync(imageBytes, imageFile.FileName);
        }

        public async Task<ImageModerationResult> AnalyzeImageAsync(byte[] imageBytes, string fileName)
        {
            try
            {
                using var content = new MultipartFormDataContent();
                var imageContent = new ByteArrayContent(imageBytes);

                // Postavi Content-Type na osnovu ekstenzije
                var extension = Path.GetExtension(fileName).ToLowerInvariant();
                imageContent.Headers.ContentType = extension switch
                {
                    ".jpg" or ".jpeg" => new MediaTypeHeaderValue("image/jpeg"),
                    ".png" => new MediaTypeHeaderValue("image/png"),
                    ".webp" => new MediaTypeHeaderValue("image/webp"),
                    _ => new MediaTypeHeaderValue("image/jpeg")
                };

                content.Add(imageContent, "file", fileName);

                var response = await _httpClient.PostAsync("/analyze-image", content);

                if (!response.IsSuccessStatusCode)
                {
                    var errorContent = await response.Content.ReadAsStringAsync();
                    _logger.LogError("Image moderation API returned error: {StatusCode} - {Error}",
                        response.StatusCode, errorContent);
                    throw new HttpRequestException(
                        $"Image moderation service returned {response.StatusCode}: {errorContent}");
                }

                var jsonResponse = await response.Content.ReadAsStringAsync();
                var result = JsonSerializer.Deserialize<ImageModerationApiResponse>(jsonResponse,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true });

                if (result == null)
                {
                    throw new InvalidOperationException("Failed to deserialize moderation response");
                }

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
                _logger.LogError(ex, "HTTP error while calling image moderation service");
                throw new Exception("Greška pri komunikaciji sa servisom za moderaciju slika", ex);
            }
            catch (TaskCanceledException ex)
            {
                _logger.LogError(ex, "Timeout while calling image moderation service");
                throw new Exception("Servis za moderaciju slika ne odgovara", ex);
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Unexpected error in image moderation");
                throw new Exception("Neočekivana greška pri analizi slike", ex);
            }
        }

        public async Task<bool> IsServiceHealthyAsync()
        {
            try
            {
                var response = await _httpClient.GetAsync("/health");
                return response.IsSuccessStatusCode;
            }
            catch (Exception ex)
            {
                _logger.LogWarning(ex, "Health check failed for image moderation service");
                return false;
            }
        }

        // DTO za deserijalizaciju odgovora
        private class ImageModerationApiResponse
        {
            public string Status { get; set; }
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