using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.Entities
{
    public class UserConnection
    {
        [Key]
        public string ConnectionId { get; set; }
        public long UserId { get; set; }
        public string? DeviceType { get; set; }
        public string? DeviceId { get; set; }
        public DateTime? ConnectedAt { get; set; }
        public DateTime? LastActivityAt { get; set; }

        public User? User { get; set; }
    }
}
