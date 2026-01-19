namespace Meadow.Models.DTOs
{
    public class CreateMeetingRequest
    {
        public string Title { get; set; } = string.Empty;
        public int ActivityTypeId { get; set; }
        public int MeetingType { get; set; }
        public int? PreferredGender { get; set; }
        public int ParticipantsCount { get; set; }
        public DateTime StartTime { get; set; }
        public DateTime EndTime { get; set; }
        public bool IsOnline { get; set; }
        public string? Location { get; set; }

        public string? OnlineMeetingLink { get; set; }

        public long? FacultyStudyProgramId { get; set; }
        public List<long> InterestIds { get; set; } = new();
    }
}