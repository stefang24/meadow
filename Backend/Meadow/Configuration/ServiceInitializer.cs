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
            services.AddScoped<IUniversityRepository, UniversityRepository>();
            services.AddScoped<IFacultyRepository, FacultyRepository>();
            services.AddScoped<IInterestRepository, InterestRepository>();


            services.AddScoped<UserService>();
            services.AddScoped<ILookupService, LookupService>();
            services.AddScoped<FacultyService>();
            services.AddScoped<UniversityService>();
            services.AddScoped<StudyProgramService>();
            services.AddScoped<StudyProgramRepository>();
            services.AddScoped<IMLService, MLService>();
            services.AddScoped<EmailDomainService>();
            services.AddScoped<FirebaseService>();
            services.AddScoped<MeetingService>();

            services.AddTransient<IEmailService, EmailService>();

            services.AddSignalR();
            return services;
        }
    }
}