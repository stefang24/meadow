namespace Meadow.Models.DTOs
{
    public class LoginResponse
    {
        public long Id { get; set; }
        public string Jwt { get; set; }
        public string Role { get; set; } = "User";
        public bool isBanned { get; set; } = false;
        public string RefreshToken { get; set; } = "";
         public bool ProfileCompleted { get; set; } = false; 
    }
}