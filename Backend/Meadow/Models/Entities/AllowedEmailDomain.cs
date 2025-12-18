using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.Entities
{
    public class AllowedEmailDomain
    {
        public int Id { get; set; }

        [Required(ErrorMessage = "Domain ne sme biti prazan.")]
        public string Domain { get; set; }
    }
}
