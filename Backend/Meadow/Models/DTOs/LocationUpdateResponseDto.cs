namespace Meadow.Models.DTOs;
public class LocationUpdateResponseDto
{
    public bool Success { get; set; }
    public string Message { get; set; }
    public string? LastUpdate { get; set; }
    public long? UserId { get; set; }
}