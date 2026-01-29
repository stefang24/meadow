namespace Meadow.Models.Entities;

public class MeetingInterest
{
    public long MeetingId { get; set; }
    public Meeting Meeting { get; set; }

    public long InterestId { get; set; }
    public Interest Interest { get; set; }
}
