using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.DTOs
{
    public class CreateMeetingRequest
    {
        [Required]
        public string Title { get; set; }

        [Required]
        public string MeetingVisibility { get; set; }

        [Required]
        public int MeetingFormat { get; set; }

        public int? PreferredGender { get; set; }

        [Required]
        [Range(2, 50)]
        public int ParticipantsCount { get; set; }

        // ✅ Changed to string
        [Required]
        public string MeetingDate { get; set; } // ISO format: "2025-01-25"

        // ✅ Changed to string
        [Required]
        public string StartTime { get; set; } // ISO format: "10:00:00"

        // ✅ Changed to string
        [Required]
        public string EndTime { get; set; } // ISO format: "12:00:00"

        [Required]
        public bool IsOnline { get; set; }

        public string? Location { get; set; }

        public string? OnlineMeetingLink { get; set; }

        public long? FacultyStudyProgramId { get; set; }

        [Required]
        public List<long> InterestIds { get; set; } = new List<long>();

        public List<long>? InvitedUserIds { get; set; }
    }
}