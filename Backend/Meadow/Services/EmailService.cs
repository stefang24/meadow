
using System.Net.Mail;

namespace Meadow.Services
{
    public class EmailService : IEmailService
    {
        private readonly IConfiguration _configuration;

        public EmailService(IConfiguration configuration)
        {
            _configuration = configuration;
        }

        public async Task SendVerificationEmail(string recipientEmail, string verificationUrl)
        {
            var emailBody = $@"
                <html>
                    <body>
                        <h2>Zdravo!</h2>
                        <p>Hvala na registraciji. Molimo kliknite na link ispod da potvrdite vašu e-mail adresu:</p>
                        <p><a href='{verificationUrl}' style='display: inline-block; padding: 10px 20px; background-color: #007bff; color: white; text-decoration: none; border-radius: 5px;'>
                            POTVRDI E-MAIL ADRESU
                        </a></p>
                        <p>Ako niste tražili ovu registraciju, možete ignorisati ovaj e-mail.</p>
                        <p>Link za verifikaciju: {verificationUrl}</p>
                    </body>
                </html>";

            var smtpHost = _configuration["SmtpSettings:Host"];
            var smtpPort = int.Parse(_configuration["SmtpSettings:Port"] ?? "587");
            var smtpUser = _configuration["SmtpSettings:Username"];
            var smtpPass = _configuration["SmtpSettings:Password"];
            var senderEmail = _configuration["SmtpSettings:SenderEmail"] ?? "no-reply@yourdomain.com";


            using (var client = new SmtpClient(smtpHost, smtpPort))
            {
                client.Credentials = new System.Net.NetworkCredential(smtpUser, smtpPass);
                client.EnableSsl = true;

                var mailMessage = new MailMessage(senderEmail, recipientEmail)
                {
                    Subject = "Potvrdite Vašu E-mail Adresu",
                    Body = emailBody,
                    IsBodyHtml = true
                };

                await client.SendMailAsync(mailMessage);
            }
        }
    }
}
