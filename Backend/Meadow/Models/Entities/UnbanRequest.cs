using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    [Table("UnbanRequests")]
    public class UnbanRequest
    {
        [Key]
        public long RequestId { get; set; }

        [Required]
        public long UserId { get; set; }

        [Required]
        public long BanId { get; set; }

        [Required]
        public string RequestMessage { get; set; }

        [Required]
        public DateTime RequestedAt { get; set; } = DateTime.UtcNow;

        [Required]
        [StringLength(50)]
        public string Status { get; set; } = "Pending"; // Pending, Approved, Rejected

        public long? ReviewedBy { get; set; }

        public DateTime? ReviewedAt { get; set; }

        public string? AdminResponse { get; set; }

        // Navigation properties
        [ForeignKey("UserId")]
        public virtual User User { get; set; }

        [ForeignKey("BanId")]
        public virtual UserBan Ban { get; set; }

        [ForeignKey("ReviewedBy")]
        public virtual User? ReviewedByUser { get; set; }
    }
}
