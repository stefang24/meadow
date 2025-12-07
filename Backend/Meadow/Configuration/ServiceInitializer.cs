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
            services.AddScoped<FacultyService>();
            services.AddScoped<UniversityService>();
            services.AddScoped<StudyProgramService>();
            services.AddScoped<FacultyRepository>();
            services.AddScoped<UniversityRepository>();
            services.AddScoped<StudyProgramRepository>();
            

            return services;
        }
    }
}