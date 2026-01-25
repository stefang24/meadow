using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.DTOs
{
    public class RespondToInvitationRequest
    {
        [Required]
        public string Response { get; set; } // "Accepted" or "Declined"
    }
}
