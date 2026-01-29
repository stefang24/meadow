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
    [Authorize(Roles = "Admin")]
    public class AdminController : ControllerBase
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<AdminController> _logger;

        public AdminController(MeadowDbContext context, ILogger<AdminController> logger)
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

        [HttpGet("reports")]
        public async Task<IActionResult> GetAllReports([FromQuery] string? status = null)
        {
            var query = _context.UserReports
                .Include(r => r.Reporter)
                .Include(r => r.ReportedUser)
                .Include(r => r.ReviewedByUser)
                .AsQueryable();

            // Filter by status if provided
            if (!string.IsNullOrEmpty(status))
            {
                query = query.Where(r => r.Status == status);
            }

            var reports = await query
                .OrderByDescending(r => r.ReportedAt)
                .Select(r => new
                {
                    reportId = r.ReportId,
                    reporter = new
                    {
                        userId = r.ReporterId,
                        firstName = r.Reporter.FirstName,
                        lastName = r.Reporter.LastName,
                        email = r.Reporter.Email
                    },
                    reportedUser = new
                    {
                        userId = r.ReportedUserId,
                        firstName = r.ReportedUser.FirstName,
                        lastName = r.ReportedUser.LastName,
                        email = r.ReportedUser.Email,
                        reportCount = r.ReportedUser.ReportCount,
                        isBanned = r.ReportedUser.IsBanned
                    },
                    reason = r.Reason,
                    description = r.Description,
                    status = r.Status,
                    reportedAt = r.ReportedAt,
                    reviewedBy = r.ReviewedBy != null ? new
                    {
                        userId = r.ReviewedBy,
                        firstName = r.ReviewedByUser!.FirstName,
                        lastName = r.ReviewedByUser!.LastName
                    } : null,
                    reviewedAt = r.ReviewedAt,
                    adminNotes = r.AdminNotes
                })
                .ToListAsync();

            var stats = new
            {
                total = reports.Count,
                pending = reports.Count(r => r.status == "Pending"),
                underReview = reports.Count(r => r.status == "UnderReview"),
                resolved = reports.Count(r => r.status == "Resolved"),
                dismissed = reports.Count(r => r.status == "Dismissed")
            };

            return Ok(new { reports, stats });
        }

        [HttpGet("reports/user/{userId}")]
        public async Task<IActionResult> GetUserReports(long userId)
        {
            var user = await _context.Users.FindAsync(userId);
            if (user == null)
                return NotFound(new { message = "User not found" });

            var reports = await _context.UserReports
                .Where(r => r.ReportedUserId == userId)
                .Include(r => r.Reporter)
                .OrderByDescending(r => r.ReportedAt)
                .Select(r => new
                {
                    reportId = r.ReportId,
                    reporter = new
                    {
                        userId = r.ReporterId,
                        firstName = r.Reporter.FirstName,
                        lastName = r.Reporter.LastName
                    },
                    reason = r.Reason,
                    description = r.Description,
                    status = r.Status,
                    reportedAt = r.ReportedAt
                })
                .ToListAsync();

            return Ok(new
            {
                user = new
                {
                    userId = user.Id,
                    firstName = user.FirstName,
                    lastName = user.LastName,
                    email = user.Email,
                    reportCount = user.ReportCount,
                    isBanned = user.IsBanned,
                    bannedAt = user.BannedAt
                },
                reports,
                totalReports = reports.Count
            });
        }

        [HttpPut("reports/{reportId}")]
        public async Task<IActionResult> UpdateReport(long reportId, [FromBody] UpdateReportDto dto)
        {
            var adminId = GetUserId();
            if (adminId == 0) return Unauthorized();

            var report = await _context.UserReports.FindAsync(reportId);
            if (report == null)
                return NotFound(new { message = "Report not found" });

            report.Status = dto.Status;
            report.AdminNotes = dto.AdminNotes;
            report.ReviewedBy = adminId;
            report.ReviewedAt = DateTime.UtcNow;

            await _context.SaveChangesAsync();

            _logger.LogInformation("Admin {AdminId} updated report {ReportId} to status {Status}",
                adminId, reportId, dto.Status);

            return Ok(new { message = "Report updated successfully" });
        }

        [HttpPost("ban")]
        public async Task<IActionResult> BanUser([FromBody] BanUserDto dto)
        {
            var adminId = GetUserId();
            if (adminId == 0) return Unauthorized();

            var user = await _context.Users.FindAsync(dto.UserId);
            if (user == null)
                return NotFound(new { message = "User not found" });

            if (user.IsBanned)
                return BadRequest(new { message = "User is already banned" });

            // Create ban record
            var ban = new UserBan
            {
                UserId = dto.UserId,
                BannedBy = adminId,
                BanType = "ManualBan",
                Reason = dto.Reason,
                BannedAt = DateTime.UtcNow,
                ExpiresAt = dto.ExpiresAt,
                IsActive = true
            };

            _context.UserBans.Add(ban);

            // Update user
            user.IsBanned = true;
            user.BannedAt = DateTime.UtcNow;

            await _context.SaveChangesAsync();

            _logger.LogInformation("Admin {AdminId} manually banned user {UserId}: {Reason}",
                adminId, dto.UserId, dto.Reason);

            return Ok(new
            {
                message = "User banned successfully",
                banId = ban.BanId,
                bannedAt = ban.BannedAt
            });
        }

        [HttpGet("banned-users")]
        public async Task<IActionResult> GetBannedUsers()
        {
            var bannedUsers = await _context.UserBans
                .Where(b => b.IsActive)
                .Include(b => b.User)
                .Include(b => b.BannedByUser)
                .OrderByDescending(b => b.BannedAt)
                .Select(b => new
                {
                    banId = b.BanId,
                    user = new
                    {
                        userId = b.UserId,
                        firstName = b.User.FirstName,
                        lastName = b.User.LastName,
                        email = b.User.Email,
                        reportCount = b.User.ReportCount
                    },
                    banType = b.BanType,
                    reason = b.Reason,
                    bannedAt = b.BannedAt,
                    expiresAt = b.ExpiresAt,
                    bannedBy = b.BannedBy != null ? new
                    {
                        userId = b.BannedBy,
                        firstName = b.BannedByUser!.FirstName,
                        lastName = b.BannedByUser!.LastName
                    } : null
                })
                .ToListAsync();

            return Ok(new
            {
                bannedUsers,
                count = bannedUsers.Count
            });
        }

        [HttpGet("unban-requests")]
        public async Task<IActionResult> GetUnbanRequests([FromQuery] string? status = null)
        {
            var query = _context.UnbanRequests
                .Include(r => r.User)
                .Include(r => r.Ban)
                .Include(r => r.ReviewedByUser)
                .AsQueryable();

            if (!string.IsNullOrEmpty(status))
            {
                query = query.Where(r => r.Status == status);
            }

            var requests = await query
                .OrderByDescending(r => r.RequestedAt)
                .Select(r => new
                {
                    requestId = r.RequestId,
                    user = new
                    {
                        userId = r.UserId,
                        firstName = r.User.FirstName,
                        lastName = r.User.LastName,
                        email = r.User.Email,
                        reportCount = r.User.ReportCount
                    },
                    ban = new
                    {
                        banId = r.BanId,
                        banType = r.Ban.BanType,
                        reason = r.Ban.Reason,
                        bannedAt = r.Ban.BannedAt
                    },
                    requestMessage = r.RequestMessage,
                    requestedAt = r.RequestedAt,
                    status = r.Status,
                    reviewedBy = r.ReviewedBy != null ? new
                    {
                        userId = r.ReviewedBy,
                        firstName = r.ReviewedByUser!.FirstName,
                        lastName = r.ReviewedByUser!.LastName
                    } : null,
                    reviewedAt = r.ReviewedAt,
                    adminResponse = r.AdminResponse
                })
                .ToListAsync();

            return Ok(new
            {
                requests,
                count = requests.Count,
                pending = requests.Count(r => r.status == "Pending")
            });
        }

        [HttpPut("unban-requests/{requestId}")]
        public async Task<IActionResult> ReviewUnbanRequest(long requestId, [FromBody] ReviewUnbanRequestDto dto)
        {
            var adminId = GetUserId();
            if (adminId == 0) return Unauthorized();

            var request = await _context.UnbanRequests
                .Include(r => r.Ban)
                .Include(r => r.User)
                .FirstOrDefaultAsync(r => r.RequestId == requestId);

            if (request == null)
                return NotFound(new { message = "Unban request not found" });

            // Update request
            request.Status = dto.Approved ? "Approved" : "Rejected";
            request.ReviewedBy = adminId;
            request.ReviewedAt = DateTime.UtcNow;
            request.AdminResponse = dto.Response;

            // If approved, unban the user
            if (dto.Approved)
            {
                // Deactivate ban
                request.Ban.IsActive = false;
                request.Ban.UnbannedBy = adminId;
                request.Ban.UnbannedAt = DateTime.UtcNow;
                request.Ban.UnbanReason = dto.Response;

                // Update user
                request.User.IsBanned = false;
                request.User.BannedAt = null;
                request.User.ReportCount = 0;

                _logger.LogInformation("Admin {AdminId} unbanned user {UserId}", adminId, request.UserId);
            }
            else
            {
                _logger.LogInformation("Admin {AdminId} rejected unban request from user {UserId}",
                    adminId, request.UserId);
            }

            await _context.SaveChangesAsync();

            return Ok(new
            {
                message = dto.Approved ? "User unbanned successfully" : "Unban request rejected",
                approved = dto.Approved
            });
        }

        [HttpGet("stats")]
        public async Task<IActionResult> GetStats()
        {
            var totalUsers = await _context.Users.CountAsync();
            var bannedUsers = await _context.Users.CountAsync(u => u.IsBanned);
            var totalReports = await _context.UserReports.CountAsync();
            var pendingReports = await _context.UserReports.CountAsync(r => r.Status == "Pending");
            var pendingUnbanRequests = await _context.UnbanRequests.CountAsync(r => r.Status == "Pending");
            var autoBans = await _context.UserBans.CountAsync(b => b.BanType == "AutoBan" && b.IsActive);
            var manualBans = await _context.UserBans.CountAsync(b => b.BanType == "ManualBan" && b.IsActive);

            // Top reported users
            var topReportedUsers = await _context.Users
                .Where(u => u.ReportCount > 0)
                .OrderByDescending(u => u.ReportCount)
                .Take(10)
                .Select(u => new
                {
                    userId = u.Id,
                    firstName = u.FirstName,
                    lastName = u.LastName,
                    reportCount = u.ReportCount,
                    isBanned = u.IsBanned
                })
                .ToListAsync();

            return Ok(new
            {
                users = new { total = totalUsers, banned = bannedUsers },
                reports = new { total = totalReports, pending = pendingReports },
                bans = new { total = bannedUsers, autoBans, manualBans },
                unbanRequests = new { pending = pendingUnbanRequests },
                topReportedUsers
            });
        }
    }

    public class UpdateReportDto
    {
        public string Status { get; set; } = string.Empty; // UnderReview, Resolved, Dismissed
        public string? AdminNotes { get; set; }
    }

    public class BanUserDto
    {
        public long UserId { get; set; }
        public string Reason { get; set; } = string.Empty;
        public DateTime? ExpiresAt { get; set; }
    }

    public class ReviewUnbanRequestDto
    {
        public bool Approved { get; set; }
        public string Response { get; set; } = string.Empty;
    }
}