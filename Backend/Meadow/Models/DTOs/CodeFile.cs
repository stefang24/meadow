namespace Meadow.Models.DTOs;

public class NearbyUserDto
{
    public long UserId { get; set; }
    public string? FirstName { get; set; }
    public string? LastName { get; set; }
    public string? Picture { get; set; }
    public double Latitude { get; set; }
    public double Longitude { get; set; }
    public double DistanceInMeters { get; set; }
}

public class NearbyUsersResponseDto
{
    public bool Success { get; set; }
    public string Message { get; set; }
    public List<NearbyUserDto> Users { get; set; } = new List<NearbyUserDto>();
    public int TotalCount { get; set; }
}