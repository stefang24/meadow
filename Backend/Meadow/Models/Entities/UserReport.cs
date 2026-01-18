using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    [Table("UserReports")]
    public class UserReport
    {
        [Key]
        public long ReportId { get; set; }

        [Required]
        public long ReporterId { get; set; }

        [Required]
        public long ReportedUserId { get; set; }

        [Required]
        [StringLength(100)]
        public string Reason { get; set; } // Harassment, Spam, Inappropriate, Fake, Other

        public string? Description { get; set; }

        [Required]
        public DateTime ReportedAt { get; set; } = DateTime.UtcNow;

        [Required]
        [StringLength(50)]
        public string Status { get; set; } = "Pending"; // Pending, UnderReview, Resolved, Dismissed

        public long? ReviewedBy { get; set; }

        public DateTime? ReviewedAt { get; set; }

        public string? AdminNotes { get; set; }

        // Navigation properties
        [ForeignKey("ReporterId")]
        public virtual User Reporter { get; set; }

        [ForeignKey("ReportedUserId")]
        public virtual User ReportedUser { get; set; }

        [ForeignKey("ReviewedBy")]
        public virtual User? ReviewedByUser { get; set; }
    }
}
