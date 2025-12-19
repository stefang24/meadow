using MapsterMapper;
using Meadow.Common.Mapping;
using Meadow.Repositories;
using Meadow.Services;
using Meadow.Services.ExternalSystems.MLService;

namespace Meadow.Configuration
{
    public static class ServiceInitializer
    {
        public static IServiceCollection InitializeServices(this IServiceCollection services)
        {
            services.AddMapster();

            services.AddScoped<UserRepository>();
            services.AddScoped<UserService>();
            services.AddScoped<FacultyService>();
            services.AddScoped<UniversityService>();
            services.AddScoped<StudyProgramService>();
            services.AddScoped<FacultyRepository>();
            services.AddScoped<UniversityRepository>();
            services.AddScoped<StudyProgramRepository>();
            services.AddScoped<IMLService, MLService>();
            services.AddScoped<EmailDomainService>();

            services.AddTransient<IEmailService, EmailService>();
            return services;
        }
    }
}