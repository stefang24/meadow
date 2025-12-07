namespace Meadow.Models
{
    public class ChangePasswordDto
    {
        public long UserId { get; set; }
        public string CurrentPassword { get; set; } = string.Empty;
        public string NewPassword { get; set; } = string.Empty;
    }
}