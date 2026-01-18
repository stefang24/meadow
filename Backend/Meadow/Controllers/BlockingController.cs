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
    public class BlockingController : ControllerBase
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<BlockingController> _logger;

        public BlockingController(MeadowDbContext context, ILogger<BlockingController> logger)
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

        [HttpPost("block")]
        public async Task<IActionResult> BlockUser([FromBody] BlockUserDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            // Can't block yourself
            if (userId == dto.UserIdToBlock)
                return BadRequest(new { message = "You cannot block yourself" });

            // Check if target user exists
            var targetUser = await _context.Users.FindAsync(dto.UserIdToBlock);
            if (targetUser == null)
                return NotFound(new { message = "User not found" });

            // Check if already blocked
            var existingBlock = await _context.UserBlocks
                .FirstOrDefaultAsync(b => b.BlockerId == userId && b.BlockedId == dto.UserIdToBlock);

            if (existingBlock != null)
                return BadRequest(new { message = "User is already blocked" });

            // Create block
            var block = new UserBlock
            {
                BlockerId = userId,
                BlockedId = dto.UserIdToBlock,
                Reason = dto.Reason,
                BlockedAt = DateTime.UtcNow
            };

            _context.UserBlocks.Add(block);
            await _context.SaveChangesAsync();

            _logger.LogInformation("User {BlockerId} blocked user {BlockedId}", userId, dto.UserIdToBlock);

            return Ok(new
            {
                message = "User blocked successfully",
                blockId = block.BlockId,
                blockedAt = block.BlockedAt
            });
        }

        [HttpPost("unblock")]
        public async Task<IActionResult> UnblockUser([FromBody] UnblockUserDto dto)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            // Find block
            var block = await _context.UserBlocks
                .FirstOrDefaultAsync(b => b.BlockerId == userId && b.BlockedId == dto.UserIdToUnblock);

            if (block == null)
                return NotFound(new { message = "Block not found" });

            // Remove block
            _context.UserBlocks.Remove(block);
            await _context.SaveChangesAsync();

            _logger.LogInformation("User {BlockerId} unblocked user {UnblockedId}", userId, dto.UserIdToUnblock);

            return Ok(new { message = "User unblocked successfully" });
        }

        [HttpGet("blocked-users")]
        public async Task<IActionResult> GetBlockedUsers()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            var blockedUsers = await _context.UserBlocks
                .Where(b => b.BlockerId == userId)
                .Include(b => b.BlockedUser)
                .Select(b => new
                {
                    blockId = b.BlockId,
                    userId = b.BlockedId,
                    firstName = b.BlockedUser.FirstName,
                    lastName = b.BlockedUser.LastName,
                    email = b.BlockedUser.Email,
                    picture = b.BlockedUser.Picture,
                    blockedAt = b.BlockedAt,
                    reason = b.Reason
                })
                .OrderByDescending(b => b.blockedAt)
                .ToListAsync();

            return Ok(new
            {
                blockedUsers,
                count = blockedUsers.Count
            });
        }

        [HttpGet("is-blocked/{targetUserId}")]
        public async Task<IActionResult> IsBlocked(long targetUserId)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            // Check if I blocked them
            var iBlockedThem = await _context.UserBlocks
                .AnyAsync(b => b.BlockerId == userId && b.BlockedId == targetUserId);

            // Check if they blocked me
            var theyBlockedMe = await _context.UserBlocks
                .AnyAsync(b => b.BlockerId == targetUserId && b.BlockedId == userId);

            return Ok(new
            {
                iBlockedThem,
                theyBlockedMe,
                isBlocked = iBlockedThem || theyBlockedMe
            });
        }

        [HttpGet("blocked-by")]
        public async Task<IActionResult> GetBlockedBy()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            var blockedByUsers = await _context.UserBlocks
                .Where(b => b.BlockedId == userId)
                .Include(b => b.Blocker)
                .Select(b => new
                {
                    blockId = b.BlockId,
                    userId = b.BlockerId,
                    firstName = b.Blocker.FirstName,
                    lastName = b.Blocker.LastName,
                    blockedAt = b.BlockedAt
                })
                .OrderByDescending(b => b.blockedAt)
                .ToListAsync();

            return Ok(new
            {
                blockedByUsers,
                count = blockedByUsers.Count
            });
        }
    }
    public class BlockUserDto
    {
        public long UserIdToBlock { get; set; }
        public string? Reason { get; set; }
    }

    public class UnblockUserDto
    {
        public long UserIdToUnblock { get; set; }
    }
}