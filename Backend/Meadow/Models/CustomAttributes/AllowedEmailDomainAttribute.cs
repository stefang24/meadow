using System.ComponentModel.DataAnnotations;
using System.Linq;
using Meadow.Services;
using Microsoft.Extensions.DependencyInjection;

namespace Meadow.Models.CustomAttributes
{
    public class AllowedEmailDomainAttribute : ValidationAttribute
    {
        protected override ValidationResult? IsValid(object? value, ValidationContext validationContext)
        {
            if (value == null || string.IsNullOrWhiteSpace(value.ToString()))
            {
                return ValidationResult.Success; // Let [Required] handle empty values
            }

            if (value is string email)
            {
                // Get the EmailDomainService from DI container
                var emailDomainService = validationContext.GetService<EmailDomainService>();

                if (emailDomainService == null)
                {
                    return new ValidationResult("Servis za validaciju email domena nije dostupan.");
                }

                var domain = email.Split('@').Last();

                // Check database for allowed domain
                var isAllowed = emailDomainService.isAllowedDomain(email).Result;

                if (!isAllowed)
                {
                    return new ValidationResult(
                        ErrorMessage ?? $"Email domen '{domain}' nije dozvoljen. Email mora biti sa dozvoljenog fakultetskog domena."
                    );
                }

                return ValidationResult.Success;
            }

            return new ValidationResult("Neispravan email.");
        }
    }
}