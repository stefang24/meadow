using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    [Table("UserBans")]
    public class UserBan
    {
        [Key]
        public long BanId { get; set; }

        [Required]
        public long UserId { get; set; }

        public long? BannedBy { get; set; }

        [Required]
        [StringLength(50)]
        public string BanType { get; set; } // AutoBan, ManualBan

        [Required]
        public string Reason { get; set; }

        [Required]
        public DateTime BannedAt { get; set; } = DateTime.UtcNow;

        public DateTime? ExpiresAt { get; set; }

        [Required]
        public bool IsActive { get; set; } = true;

        public long? UnbannedBy { get; set; }

        public DateTime? UnbannedAt { get; set; }

        public string? UnbanReason { get; set; }

        // Navigation properties
        [ForeignKey("UserId")]
        public virtual User User { get; set; }

        [ForeignKey("BannedBy")]
        public virtual User? BannedByUser { get; set; }

        [ForeignKey("UnbannedBy")]
        public virtual User? UnbannedByUser { get; set; }
    }
}
