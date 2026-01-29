using FirebaseAdmin;
using FirebaseAdmin.Messaging;
using Google.Apis.Auth.OAuth2;
using Microsoft.EntityFrameworkCore;
using Meadow.Context;

namespace Meadow.Services
{
    public class FirebaseService
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<FirebaseService> _logger;
        private static bool _isInitialized = false;

        public FirebaseService(MeadowDbContext context, ILogger<FirebaseService> logger)
        {
            _context = context;
            _logger = logger;

            InitializeFirebase();
        }

        /// <summary>
        /// Initialize Firebase Admin SDK
        /// </summary>
        private void InitializeFirebase()
        {
            if (_isInitialized) return;

            try
            {
                // ✅ Option 1: Using service account JSON file
                var credential = GoogleCredential.FromFile("firebase-service-account.json");

                FirebaseApp.Create(new AppOptions
                {
                    Credential = credential
                });

                _isInitialized = true;
                _logger.LogInformation("Firebase initialized successfully");
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Failed to initialize Firebase");
            }

            /* ✅ Option 2: Using environment variable
            var credential = GoogleCredential.FromFile(
                Environment.GetEnvironmentVariable("FIREBASE_SERVICE_ACCOUNT_PATH")
            );
            */
        }

        /// <summary>
        /// Send notification to a specific user
        /// </summary>
        public async Task<bool> SendNotificationToUser(
            long userId,
            string title,
            string body,
            Dictionary<string, string>? data = null)
        {
            try
            {
                // Get all active devices for this user
                var devices = await _context.UserDevices
                    .Where(d => d.UserId == userId && (d.IsActive ?? false))
                    .ToListAsync();

                if (!devices.Any())
                {
                    _logger.LogWarning($"No active devices found for user {userId}");
                    return false;
                }

                var tasks = devices.Select(device =>
                    SendNotificationToToken(device.FcmToken, title, body, data)
                );

                var results = await Task.WhenAll(tasks);
                return results.Any(r => r);
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, $"Error sending notification to user {userId}");
                return false;
            }
        }

        /// <summary>
        /// Send notification to a specific FCM token
        /// </summary>
        public async Task<bool> SendNotificationToToken(
            string fcmToken,
            string title,
            string body,
            Dictionary<string, string>? data = null)
        {
            try
            {
                var messageData = new Dictionary<string, string>
                {
                    { "title", title },
                    { "body", body }
                };

                var message = new Message
                {
                    Token = fcmToken,
                    Notification = new Notification
                    {
                        Title = title,
                        Body = body
                    },
                    Data = messageData,
                    Android = new AndroidConfig
                    {
                        Priority = Priority.High,
                        Notification = new AndroidNotification
                        {
                            Sound = "default",
                            ChannelId = "meadow_chat_channel",
                            Tag = null
                        }
                    }
                };

                string response = await FirebaseMessaging.DefaultInstance.SendAsync(message);

                _logger.LogInformation($"Notification sent successfully: {response}");
                return true;
            }
            catch (FirebaseMessagingException ex)
            {
                _logger.LogError(ex, $"Firebase error sending notification: {ex.MessagingErrorCode}");

                if (ex.MessagingErrorCode == MessagingErrorCode.Unregistered ||
                    ex.MessagingErrorCode == MessagingErrorCode.InvalidArgument)
                {
                    await DeactivateDeviceByToken(fcmToken);
                }

                return false;
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error sending notification");
                return false;
            }
        }

        /// <summary>
        /// Send notification to multiple users
        /// </summary>
        public async Task SendNotificationToMultipleUsers(
            List<long> userIds,
            string title,
            string body,
            Dictionary<string, string>? data = null)
        {
            var tasks = userIds.Select(userId =>
                SendNotificationToUser(userId, title, body, data)
            );

            await Task.WhenAll(tasks);
        }

        /// <summary>
        /// Deactivate device when token is invalid
        /// </summary>
        private async Task DeactivateDeviceByToken(string fcmToken)
        {
            try
            {
                var device = await _context.UserDevices
                    .FirstOrDefaultAsync(d => d.FcmToken == fcmToken);

                if (device != null)
                {
                    device.IsActive = false;
                    await _context.SaveChangesAsync();
                    _logger.LogInformation($"Device deactivated: {fcmToken}");
                }
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error deactivating device");
            }
        }
    }
}