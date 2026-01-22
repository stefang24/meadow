using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Meadow.Context;
using Meadow.Models.Entities;
using Meadow.Services;
using System.Security.Claims;

namespace Meadow.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    [Authorize]
    public class NotificationController : ControllerBase
    {
        private readonly MeadowDbContext _context;
        private readonly FirebaseService _firebaseService;
        private readonly ILogger<NotificationController> _logger;

        public NotificationController(
            MeadowDbContext context,
            FirebaseService firebaseService,
            ILogger<NotificationController> logger)
        {
            _context = context;
            _firebaseService = firebaseService;
            _logger = logger;
        }

        private long GetUserId()
        {
            var userIdClaim = User.FindFirst("userId")?.Value
                ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }

        /// <summary>
        /// Register or update FCM token for current user
        /// POST /api/notification/register-token
        /// </summary>
        [HttpPost("register-token")]
        public async Task<IActionResult> RegisterFcmToken([FromBody] RegisterTokenDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                // Check if token already exists for this user
                var existingDevice = await _context.UserDevices
                    .FirstOrDefaultAsync(d => d.UserId == userId && d.FcmToken == dto.FcmToken);

                if (existingDevice != null)
                {
                    // Update existing device
                    existingDevice.LastActiveAt = DateTime.UtcNow;
                    existingDevice.IsActive = true;
                    existingDevice.DeviceType = dto.DeviceType ?? existingDevice.DeviceType;
                    existingDevice.DeviceModel = dto.DeviceModel ?? existingDevice.DeviceModel;
                }
                else
                {
                    // Create new device
                    var newDevice = new UserDevice
                    {
                        UserId = userId,
                        FcmToken = dto.FcmToken,
                        DeviceType = dto.DeviceType ?? "Android",
                        DeviceModel = dto.DeviceModel,
                        RegisteredAt = DateTime.UtcNow,
                        LastActiveAt = DateTime.UtcNow,
                        IsActive = true
                    };

                    _context.UserDevices.Add(newDevice);
                }

                await _context.SaveChangesAsync();

                _logger.LogInformation($"FCM token registered for user {userId}");

                return Ok(new
                {
                    success = true,
                    message = "FCM token registered successfully"
                });
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error registering FCM token");
                return StatusCode(500, new { message = "Failed to register token" });
            }
        }

        /// <summary>
        /// Remove FCM token (on logout)
        /// POST /api/notification/unregister-token
        /// </summary>
        [HttpPost("unregister-token")]
        public async Task<IActionResult> UnregisterFcmToken([FromBody] UnregisterTokenDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var device = await _context.UserDevices
                    .FirstOrDefaultAsync(d => d.UserId == userId && d.FcmToken == dto.FcmToken);

                if (device != null)
                {
                    device.IsActive = false;
                    await _context.SaveChangesAsync();
                }

                return Ok(new { success = true, message = "Token unregistered" });
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error unregistering FCM token");
                return StatusCode(500, new { message = "Failed to unregister token" });
            }
        }

        /// <summary>
        /// Test endpoint - send test notification
        /// POST /api/notification/test
        /// </summary>
        [HttpPost("test")]
        public async Task<IActionResult> SendTestNotification()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var success = await _firebaseService.SendNotificationToUser(
                    userId,
                    "Test Notification",
                    "This is a test notification from Meadow!",
                    new Dictionary<string, string>
                    {
                        { "type", "test" },
                        { "timestamp", DateTime.UtcNow.ToString("o") }
                    }
                );

                if (success)
                {
                    return Ok(new { success = true, message = "Test notification sent" });
                }
                else
                {
                    return BadRequest(new { message = "Failed to send notification" });
                }
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error sending test notification");
                return StatusCode(500, new { message = ex.Message });
            }
        }

        /// <summary>
        /// Get all devices for current user
        /// GET /api/notification/my-devices
        /// </summary>
        [HttpGet("my-devices")]
        public async Task<IActionResult> GetMyDevices()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            var devices = await _context.UserDevices
                .Where(d => d.UserId == userId)
                .OrderByDescending(d => d.LastActiveAt)
                .Select(d => new
                {
                    deviceId = d.DeviceId,
                    deviceType = d.DeviceType,
                    deviceModel = d.DeviceModel,
                    registeredAt = d.RegisteredAt,
                    lastActiveAt = d.LastActiveAt,
                    isActive = d.IsActive
                })
                .ToListAsync();

            return Ok(new { devices, count = devices.Count });
        }
    }

    public class RegisterTokenDto
    {
        public string FcmToken { get; set; } = string.Empty;
        public string? DeviceType { get; set; }
        public string? DeviceModel { get; set; }
    }

    public class UnregisterTokenDto
    {
        public string FcmToken { get; set; } = string.Empty;
    }
}