namespace Meadow.Services
{
    public interface IEmailService
    {
        Task SendVerificationEmail(string recipientEmail, string verificationUrl);
        Task SendPasswordResetEmail(string recipientEmail, string resetUrl);
    }
}
