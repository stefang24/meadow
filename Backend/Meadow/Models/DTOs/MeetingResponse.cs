namespace Meadow.Models.DTOs
{
    public class MeetingResponse
    {
        public long Id { get; set; }
        public string Title { get; set; }
        public int ActivityTypeId { get; set; }
        public int MeetingType { get; set; }
        public int PreferredGender { get; set; }
        public int ParticipantsCount { get; set; }
        public TimeSpan StartTime { get; set; }
        public TimeSpan EndTime { get; set; }
        public bool IsOnline { get; set; }
        public string? Location { get; set; }
        public string? OnlineMeetingLink { get; set; }
        public long CreatorUserId { get; set; }
        public bool IsCreator { get; set; }
        public bool IsParticipant { get; set; }
        public int CurrentParticipantsCount { get; set; }
        public bool IsFull { get; set; }
        public DateTime CreatedAt { get; set; }
    }
}