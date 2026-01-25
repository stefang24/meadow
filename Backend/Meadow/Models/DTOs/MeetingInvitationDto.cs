namespace Meadow.Models.DTOs
{
    public class MeetingInvitationDto
    {
        public long Id { get; set; }
        public long MeetingId { get; set; }
        public string MeetingTitle { get; set; }
        public DateTime MeetingDate { get; set; }
        public TimeSpan StartTime { get; set; }
        public long InvitedByUserId { get; set; }
        public string InvitedByName { get; set; }
        public string? InvitedByPicture { get; set; }
        public DateTime InvitedAt { get; set; }
        public string Status { get; set; }
    }
}
