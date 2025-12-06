namespace Meadow.Services.ExternalSystems.MLService
{
    public interface IMLService
    {
        Task<string?> GetRecommendedUsersAsync();
        Task<string?> ValidateImageAsync(string imageBase64);
        Task<string?> ModerateTextAsync(string text);
    }
}
