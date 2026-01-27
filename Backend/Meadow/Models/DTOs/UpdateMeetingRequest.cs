using System.ComponentModel.DataAnnotations;

namespace Meadow.Models.DTOs
{
    public class UpdateMeetingRequest
    {
        [Required]
        public string Title { get; set; }

        public int? PreferredGender { get; set; }

        // ✅ ADDED: Missing capacity field
        [Required]
        [Range(2, 50)]
        public int ParticipantsCount { get; set; }

        // ✅ Changed to string
        [Required]
        public string MeetingDate { get; set; }

        // ✅ Changed to string
        [Required]
        public string StartTime { get; set; }

        // ✅ Changed to string
        [Required]
        public string EndTime { get; set; }

        [Required]
        public bool IsOnline { get; set; }

        public string? Location { get; set; }

        public string? OnlineMeetingLink { get; set; }

        [Required]
        public List<long> InterestIds { get; set; } = new List<long>();
    }
}