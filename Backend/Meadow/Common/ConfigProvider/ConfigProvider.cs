namespace Meadow.Common.ConfigProvider
{
    public static class ConfigProvider
    {
        private static IConfiguration? _configuration;

        /// <summary>
        /// Initialize the ConfigProvider with the application configuration.
        /// Must be called in Program.cs during startup.
        /// </summary>
        public static void Initialize(IConfiguration configuration)
        {
            _configuration = configuration ?? throw new ArgumentNullException(nameof(configuration));
        }

        // Internal accessor that ensures _configuration is not null
        private static IConfiguration Config => _configuration ?? throw new InvalidOperationException(
            "ConfigProvider has not been initialized. Call ConfigProvider.Initialize(configuration) during startup."
        );

        public static string MLServiceBaseUrl => Config["MLService:BaseUrl"] ?? throw new InvalidOperationException("MLService:BaseUrl not found in configuration.");
        public static string RecommendUsersEndpoint => Config["MLService:RecommendUsersEndpoint"] ?? throw new InvalidOperationException("MLService:RecommendUsersEndpoint not found in configuration.");
        public static string ValidateImageEndpoint => Config["MLService:ValidateImageEndpoint"] ?? throw new InvalidOperationException("MLService:ValidateImageEndpoint not found in configuration.");
        public static string ModerateTextEndpoint => Config["MLService:ModerateTextEndpoint"] ?? throw new InvalidOperationException("MLService:ModerateTextEndpoint not found in configuration.");
        public static string AuthUsername => Config["MLService:AuthUsername"] ?? throw new InvalidOperationException("MLService:AuthUsername not found in configuration.");
        public static string AuthPassword => Config["MLService:AuthPassword"] ?? throw new InvalidOperationException("MLService:AuthPassword not found in configuration.");
        public static string ContentType => Config["MLService:ContentType"] ?? throw new InvalidOperationException("MLService:ContentType not found in configuration.");
        public static string AppBaseUrl => Config["AppSettings:BaseUrl"] ?? "http://192.168.0.150:5051";
    }
}
