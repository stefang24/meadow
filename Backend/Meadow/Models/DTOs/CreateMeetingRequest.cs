namespace Meadow.Models.DTOs
{
    public class CreateMeetingRequest
    {
        public string Title { get; set; } = string.Empty;

        public int ActivityTypeId { get; set; }

        // 1=1on1, 2=Mala grupa
        public int MeetingType { get; set; }

        public int? PreferredGender { get; set; }

        public int ParticipantsCount { get; set; }

        public DateTime StartTime { get; set; }
        public DateTime EndTime { get; set; }

        public bool IsOnline { get; set; }

        public string? Location { get; set; }

        public long? FacultyStudyProgramId { get; set; }

        public List<long> InterestIds { get; set; } = new();
    }
}