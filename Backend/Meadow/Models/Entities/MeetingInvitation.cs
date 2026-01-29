namespace Meadow.Models.Entities;

public class MeetingInvitation
{
    public long Id { get; set; }
    public long MeetingId { get; set; }
    public Meeting Meeting { get; set; }

    public long InvitedUserId { get; set; }
    public User InvitedUser { get; set; }

    public DateTime InvitedAt { get; set; }

    // Status: "Pending", "Accepted", "Declined"
    public string Status { get; set; } = "Pending";

    public DateTime? RespondedAt { get; set; }
}