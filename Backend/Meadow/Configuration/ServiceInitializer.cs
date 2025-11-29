using Meadow.Repositories;
using Meadow.Services;

namespace Meadow.Configuration
{
    public static class ServiceInitializer
    {
        public static IServiceCollection InitializeServices(this IServiceCollection services)
        {
            services.AddScoped<UserRepository>();
            services.AddScoped<UserService>();

            return services;
        }
    }
}