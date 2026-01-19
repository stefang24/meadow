using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    [Table("UserDevices")]
    public class UserDevice
    {
        [Key]
        public long DeviceId { get; set; }

        [Required]
        public long? UserId { get; set; }

        [Required]
        [MaxLength(500)]
        public string? FcmToken { get; set; } = string.Empty;

        [MaxLength(50)]
        public string? DeviceType { get; set; } 

        [MaxLength(100)]
        public string? DeviceModel { get; set; }

        public DateTime? RegisteredAt { get; set; } = DateTime.UtcNow;

        public DateTime? LastActiveAt { get; set; }

        public bool? IsActive { get; set; } = true;

        [ForeignKey("UserId")]
        public virtual User User { get; set; } = null!;
    }
}
