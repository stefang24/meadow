using Meadow.Common.ConfigProvider;
using Meadow.Common.ExternalHttpClient;

namespace Meadow.Services.ExternalSystems.MLService
{
    public class MLService : IMLService
    {

        public MLService()
        {
        }

        public async Task<string?> GetRecommendedUsersAsync()
        {
            var url = $"{ConfigProvider.MLServiceBaseUrl}{ConfigProvider.RecommendUsersEndpoint}";
            var body = "{}";

            var response = await ExternalHttpClient.SendAsync(HttpMethod.Post, url, body, ConfigProvider.ContentType);
            if (response == null) return null;

            return await response.Content.ReadAsStringAsync();
        }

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
    }
}
