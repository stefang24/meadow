namespace Meadow.Services.ExternalSystems.ImageModeration
{
    public interface IImageModerationService
    {
        Task<ImageModerationResult> AnalyzeImageAsync(IFormFile imageFile);
        Task<ImageModerationResult> AnalyzeImageAsync(byte[] imageBytes, string fileName);
        Task<bool> IsServiceHealthyAsync();
    }

    public class ImageModerationResult
    {
        public string Status { get; set; } // "ACCEPT" ili "REJECT"
        public string? Reason { get; set; } // "FACE", "NSFW", "ACADEMIC", null
        public ModerationScores Scores { get; set; }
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