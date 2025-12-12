using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.DTOs
{
    public class UserInsertRequestDto
    {
        [Required(ErrorMessage = "Morate imati fakultetski email")]

        [StringLength(50, MinimumLength = 3, ErrorMessage = "Email mora imati između 3 i 50 karaktera.")]

        public string Email { get; set; }



        [Required(ErrorMessage = "Sifra je obavezna.")]

        [StringLength(100, MinimumLength = 8, ErrorMessage = "Šifra mora imati najmanje 8 karaktera.")]

        public string Password { get; set; }
    }
}
