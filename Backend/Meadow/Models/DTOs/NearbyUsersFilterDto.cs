namespace Meadow.Models.DTOs
{
    public class NearbyUsersFilterDto
    {
        public List<string>? Cities { get; set; }
        public List<string>? Genders { get; set; }
        public List<string>? StudyLevels { get; set; }
        public List<long>? UniversityIds { get; set; }
        public List<long>? FacultyIds { get; set; }
        public List<long>? InterestIds { get; set; }
        public double? MaxDistanceInMeters { get; set; }
    }
}
