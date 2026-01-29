namespace Meadow.Models.DTOs;

public class NearbyUserDto
{
    public long UserId { get; set; }
    public string? FirstName { get; set; }
    public string? LastName { get; set; }
    public string? Picture { get; set; }
    public string? Gender { get; set; }
    public string? City { get; set; }
    public string? StudyLevel { get; set; }

    public string? UniversityName { get; set; }
    public long? UniversityId { get; set; }
    public string? FacultyName { get; set; }
    public long? FacultyId { get; set; }
    public string? ProgramName { get; set; }
    public long? ProgramId { get; set; }


    public List<UserInterestDto> Interests { get; set; } = new List<UserInterestDto>();

    public double Latitude { get; set; }
    public double Longitude { get; set; }
    public double DistanceInMeters { get; set; }
    public DateTime? LastLocationUpdate { get; set; }
}

public class UserInterestDto
{
    public long InterestId { get; set; }
    public string Name { get; set; }
    public string Category { get; set; }
}

public class NearbyUsersResponseDto
{
    public bool Success { get; set; }
    public string Message { get; set; }
    public List<NearbyUserDto> Users { get; set; } = new List<NearbyUserDto>();
    public int TotalCount { get; set; }

    public NearbyUsersFilterMetadata FilterMetadata { get; set; } = new NearbyUsersFilterMetadata();
}

public class NearbyUsersFilterMetadata
{
    public List<string> AvailableCities { get; set; } = new List<string>();
    public List<string> AvailableGenders { get; set; } = new List<string>();
    public List<string> AvailableStudyLevels { get; set; } = new List<string>();
    public List<FilterUniversityDto> AvailableUniversities { get; set; } = new List<FilterUniversityDto>();
    public List<FilterFacultyDto> AvailableFaculties { get; set; } = new List<FilterFacultyDto>();
    public List<FilterInterestDto> AvailableInterests { get; set; } = new List<FilterInterestDto>();
}

public class FilterUniversityDto
{
    public long Id { get; set; }
    public string Name { get; set; }
    public int UserCount { get; set; }
}

public class FilterFacultyDto
{
    public long Id { get; set; }
    public string Name { get; set; }
    public long UniversityId { get; set; }
    public int UserCount { get; set; }
}

public class FilterInterestDto
{
    public long Id { get; set; }
    public string Name { get; set; }
    public string Category { get; set; }
    public int UserCount { get; set; }
}