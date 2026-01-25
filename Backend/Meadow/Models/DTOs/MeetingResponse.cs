namespace Meadow.Models.DTOs
{
    public class MeetingResponse
    {
        public long Id { get; set; }
        public string Title { get; set; }
        public string MeetingVisibility { get; set; }
        public int MeetingFormat { get; set; }
        public string MeetingFormatDisplay => MeetingFormat == 0 ? "One-on-One" : "Group";
        public int? PreferredGender { get; set; }
        public string PreferredGenderDisplay => PreferredGender switch
        {
            1 => "Male",
            2 => "Female",
            _ => "Any"
        };
        public int ParticipantsCount { get; set; }
        public DateTime MeetingDate { get; set; }
        public TimeSpan StartTime { get; set; }
        public TimeSpan EndTime { get; set; }
        public bool IsOnline { get; set; }
        public string? Location { get; set; }
        public string? OnlineMeetingLink { get; set; }
        public long CreatorUserId { get; set; }
        public string? CreatorName { get; set; }
        public string? CreatorPicture { get; set; }
        public long? FacultyStudyProgramId { get; set; }
        public string? FacultyName { get; set; }
        public string? StudyProgramName { get; set; }
        public long? ChatId { get; set; }
        public DateTime CreatedAt { get; set; }
        public bool IsCreator { get; set; }
        public bool IsParticipant { get; set; }
        public int CurrentParticipantsCount { get; set; }
        public bool IsFull { get; set; }
        public List<InterestDto> Interests { get; set; } = new List<InterestDto>();
        public List<MeetingParticipantDto> Participants { get; set; } = new List<MeetingParticipantDto>();
        public string? MyInvitationStatus { get; set; } // null, "Pending", "Accepted", "Declined"
    }
}