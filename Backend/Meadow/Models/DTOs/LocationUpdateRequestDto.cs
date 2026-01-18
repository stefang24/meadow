namespace Meadow.Models.DTOs;

public class LocationUpdateRequestDto
{
    public double Latitude { get; set; }
    public double Longitude { get; set; }
    public long Timestamp { get; set; }
}