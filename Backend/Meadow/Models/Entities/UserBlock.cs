using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace Meadow.Models.Entities
{
    [Table("UserBlocks")]
    public class UserBlock
    {
        [Key]
        public long BlockId { get; set; }

        [Required]
        public long BlockerId { get; set; }

        [Required]
        public long BlockedId { get; set; }

        [Required]
        public DateTime BlockedAt { get; set; } = DateTime.UtcNow;

        public string? Reason { get; set; }

        // Navigation properties
        [ForeignKey("BlockerId")]
        public virtual User Blocker { get; set; }

        [ForeignKey("BlockedId")]
        public virtual User BlockedUser { get; set; }
    }
}
