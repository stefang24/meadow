using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.Entities
{
    public class ChatParticipant
    {
        [Key]
        public long ParticipantId { get; set; }
        public long ChatId { get; set; }
        public long UserId { get; set; }
        public DateTime? JoinedAt { get; set; }
        public DateTime? LeftAt { get; set; }
        public bool IsAdmin { get; set; }
        public bool? IsMuted { get; set; }
        public long? LastReadMessageId { get; set; }

        public Chat Chat { get; set; }
        public User User { get; set; }
    }
}
