namespace Meadow.Models.Entities
{
    public class Message
    {
        public long MessageId { get; set; }
        public long ChatId { get; set; }
        public long SenderId { get; set; }
        public string MessageContent { get; set; }
        public string? MessageType { get; set; }
        public string? FileUrl { get; set; }
        public DateTime? SentAt { get; set; }
        public bool? IsEdited { get; set; }
        public DateTime? EditedAt { get; set; }
        public bool IsDeleted { get; set; }
        public DateTime? DeletedAt { get; set; }
        public long? ReplyToMessageId { get; set; }

        public Chat? Chat { get; set; }
        public User? Sender { get; set; }
        public Message? ReplyToMessage { get; set; }
        public ICollection<MessageReadReceipt>? ReadReceipts { get; set; }
    }
}
