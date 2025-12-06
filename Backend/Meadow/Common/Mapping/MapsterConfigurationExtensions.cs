using Mapster;
using MapsterMapper;
using System.Reflection;
using Microsoft.Extensions.DependencyInjection;

namespace Meadow.Common.Mapping
{
    public static class MapsterConfigurationExtensions
    {
        public static IServiceCollection AddMapster(this IServiceCollection services)
        {
            var config = TypeAdapterConfig.GlobalSettings;
            config.Scan(Assembly.GetExecutingAssembly());

            services.AddSingleton(config);
            services.AddScoped<IMapper, ServiceMapper>();

            return services;
        }
    }
}
