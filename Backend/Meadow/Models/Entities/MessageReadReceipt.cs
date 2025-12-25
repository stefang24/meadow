using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.Entities
{
    public class MessageReadReceipt
    {
        [Key]
        public long ReadReceiptId { get; set; }
        public long MessageId { get; set; }
        public long UserId { get; set; }
        public DateTime? ReadAt { get; set; }
        public Message? Message { get; set; }
        public User? User { get; set; }
    }
}
