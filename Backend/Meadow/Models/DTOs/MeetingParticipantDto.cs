namespace Meadow.Models.DTOs
{
    public class MeetingParticipantDto
    {
        public long UserId { get; set; }
        public string FirstName { get; set; }
        public string LastName { get; set; }
        public string? Picture { get; set; }
        public DateTime JoinedAt { get; set; }
    }
}
