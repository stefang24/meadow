namespace Meadow.Models.Entities;

public class MeetingParticipant
{
    public long Id { get; set; }
    public long MeetingId { get; set; }
    public Meeting Meeting { get; set; }
    public long UserId { get; set; }
    public User User { get; set; }
    public DateTime JoinedAt { get; set; }
    public bool IsActive { get; set; } = true; // false ako je napustio
}