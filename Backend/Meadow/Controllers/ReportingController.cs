using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Meadow.Context;
using Meadow.Models.Entities;
using System.Security.Claims;

namespace Meadow.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    [Authorize]
    public class ReportingController : ControllerBase
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<ReportingController> _logger;

        public ReportingController(MeadowDbContext context, ILogger<ReportingController> logger)
        {
            _context = context;
            _logger = logger;
        }

        private long GetUserId()
        {
            var userIdClaim = User.FindFirst("userId")?.Value
                ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;
            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }

        [HttpPost("report")]
        public async Task<IActionResult> ReportUser([FromBody] ReportUserDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            // Can't report yourself
            if (userId == dto.ReportedUserId)
                return BadRequest(new { message = "You cannot report yourself" });

            // Check if target user exists
            var targetUser = await _context.Users.FindAsync(dto.ReportedUserId);
            if (targetUser == null)
                return NotFound(new { message = "User not found" });

            // Check if already reported by this user (pending/under review)
            var existingReport = await _context.UserReports
                .Where(r => r.ReporterId == userId && r.ReportedUserId == dto.ReportedUserId)
                .Where(r => r.Status == "Pending" || r.Status == "UnderReview")
                .FirstOrDefaultAsync();

            if (existingReport != null)
                return BadRequest(new { message = "You have already reported this user" });

            // Create report
            var report = new UserReport
            {
                ReporterId = userId,
                ReportedUserId = dto.ReportedUserId,
                Reason = dto.Reason,
                Description = dto.Description,
                ReportedAt = DateTime.UtcNow,
                Status = "Pending"
            };

            _context.UserReports.Add(report);
            targetUser.ReportCount++;
            await _context.SaveChangesAsync();

            int reportCount = targetUser.ReportCount;

            if (reportCount >= 5 && !targetUser.IsBanned)
            {
                var ban = new UserBan
                {
                    UserId = dto.ReportedUserId,
                    BannedBy = null,
                    BanType = "AutoBan",
                    Reason = $"Automatically banned after receiving {reportCount} reports",
                    BannedAt = DateTime.UtcNow,
                    ExpiresAt = null,
                    IsActive = true
                };

                _context.UserBans.Add(ban);

                targetUser.IsBanned = true;
                targetUser.BannedAt = DateTime.UtcNow;

                await _context.SaveChangesAsync();


                _logger.LogInformation("User {ReporterId} reported user {ReportedUserId} for {Reason}",
                userId, dto.ReportedUserId, dto.Reason);
            }

            return Ok(new
            {
                message = "Report submitted successfully",
                reportId = report.ReportId,
                reportedAt = report.ReportedAt
            });
        }

        [HttpGet("my-reports")]
        public async Task<IActionResult> GetMyReports()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            var reports = await _context.UserReports
                .Where(r => r.ReporterId == userId)
                .Include(r => r.ReportedUser)
                .Select(r => new
                {
                    reportId = r.ReportId,
                    reportedUser = new
                    {
                        userId = r.ReportedUserId,
                        firstName = r.ReportedUser.FirstName,
                        lastName = r.ReportedUser.LastName
                    },
                    reason = r.Reason,
                    description = r.Description,
                    status = r.Status,
                    reportedAt = r.ReportedAt,
                    reviewedAt = r.ReviewedAt,
                    adminNotes = r.AdminNotes
                })
                .OrderByDescending(r => r.reportedAt)
                .ToListAsync();

            return Ok(new { reports, count = reports.Count });
        }

        [HttpPost("request-unban")]
        public async Task<IActionResult> RequestUnban([FromBody] RequestUnbanDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            // Check if user is banned
            var user = await _context.Users.FindAsync(userId);
            if (user == null || !user.IsBanned)
                return BadRequest(new { message = "You are not banned" });

            // Get active ban
            var activeBan = await _context.UserBans
                .Where(b => b.UserId == userId && b.IsActive)
                .OrderByDescending(b => b.BannedAt)
                .FirstOrDefaultAsync();

            if (activeBan == null)
                return BadRequest(new { message = "No active ban found" });

            // Check if already has pending request
            var pendingRequest = await _context.UnbanRequests
                .Where(r => r.UserId == userId && r.BanId == activeBan.BanId && r.Status == "Pending")
                .FirstOrDefaultAsync();

            if (pendingRequest != null)
                return BadRequest(new { message = "You already have a pending unban request" });

            // Create unban request
            var request = new UnbanRequest
            {
                UserId = userId,
                BanId = activeBan.BanId,
                RequestMessage = dto.Message,
                RequestedAt = DateTime.UtcNow,
                Status = "Pending"
            };

            _context.UnbanRequests.Add(request);
            await _context.SaveChangesAsync();

            _logger.LogInformation("User {UserId} requested unban for ban {BanId}", userId, activeBan.BanId);

            return Ok(new
            {
                message = "Unban request submitted successfully",
                requestId = request.RequestId,
                requestedAt = request.RequestedAt
            });
        }

        [HttpGet("my-ban-info")]
        public async Task<IActionResult> GetMyBanInfo()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            var user = await _context.Users.FindAsync(userId);
            if (user == null)
                return NotFound();

            if (!user.IsBanned)
                return Ok(new { isBanned = false });

            // Get active ban
            var ban = await _context.UserBans
                .Where(b => b.UserId == userId && b.IsActive)
                .OrderByDescending(b => b.BannedAt)
                .FirstOrDefaultAsync();

            if (ban == null)
                return Ok(new { isBanned = false });

            // Get pending unban request
            var unbanRequest = await _context.UnbanRequests
                .Where(r => r.BanId == ban.BanId && r.Status == "Pending")
                .FirstOrDefaultAsync();

            // Get reports that led to ban
            var reports = await _context.UserReports
                .Where(r => r.ReportedUserId == userId && r.Status != "Dismissed")
                .Include(r => r.Reporter)
                .Select(r => new
                {
                    reportId = r.ReportId,
                    reason = r.Reason,
                    description = r.Description,
                    reportedAt = r.ReportedAt
                })
                .OrderByDescending(r => r.reportedAt)
                .Take(10)
                .ToListAsync();

            return Ok(new
            {
                isBanned = true,
                ban = new
                {
                    banId = ban.BanId,
                    reason = ban.Reason,
                    banType = ban.BanType,
                    bannedAt = ban.BannedAt,
                    expiresAt = ban.ExpiresAt
                },
                reportCount = user.ReportCount,
                reports,
                unbanRequest = unbanRequest != null ? new
                {
                    requestId = unbanRequest.RequestId,
                    status = unbanRequest.Status,
                    requestedAt = unbanRequest.RequestedAt,
                    reviewedAt = unbanRequest.ReviewedAt,
                    adminResponse = unbanRequest.AdminResponse
                } : null,
                canRequestUnban = unbanRequest == null
            });
        }
    }

    public class ReportUserDto
    {
        public long ReportedUserId { get; set; }
        public string Reason { get; set; } = string.Empty; // Harassment, Spam, Inappropriate, Fake, Other
        public string? Description { get; set; }
    }

    public class RequestUnbanDto
    {
        public string Message { get; set; } = string.Empty;
    }
}