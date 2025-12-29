namespace Meadow.Models.Entities
{
    public class Chat
    {
        public long ChatId { get; set; }
        public string? ChatType { get; set; }
        public string? ChatName { get; set; }
        public string? ChatImageUrl { get; set; }
        public DateTime? CreatedAt { get; set; }
        public long? CreatedBy { get; set; }
        public DateTime? LastMessageAt { get; set; }
        public bool? IsActive { get; set; }

        public ICollection<ChatParticipant>? Participants { get; set; }
        public ICollection<Message>? Messages { get; set; }
    }
}
