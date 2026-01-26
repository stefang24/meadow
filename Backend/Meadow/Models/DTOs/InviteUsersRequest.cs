using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.DTOs
{
    public class InviteUsersRequest
    {
        [Required]
        public List<long> UserIds { get; set; }
    }
}
