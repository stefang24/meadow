using System;

using System.ComponentModel.DataAnnotations;

using System.Linq;



namespace Meadow.Models.CustomAttributes

{

    public class AllowedEmailDomainAttribute : ValidationAttribute

    {

        private readonly string[] _allowedDomains;





        public AllowedEmailDomainAttribute(params string[] allowedDomains)

        {

            _allowedDomains = allowedDomains ?? Array.Empty<string>();

        }



        protected override ValidationResult? IsValid(object? value, ValidationContext validationContext)

        {

            if (value is string email)

            {

                var domain = email.Split('@').Last();

                if (!_allowedDomains.Contains(domain))

                {

                    return new ValidationResult("Email mora biti sa dozvoljenog fakultetskog domena.");

                }



                return ValidationResult.Success;

            }



            return new ValidationResult("Neispravan email.");

        }

    }



}