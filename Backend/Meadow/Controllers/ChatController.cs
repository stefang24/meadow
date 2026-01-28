using Meadow.Common.Helpers.JsonHelper;
using Meadow.Context;
using Meadow.Hubs;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace Meadow.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    [Authorize]
    public class ChatController : ControllerBase
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<ChatController> _logger;
        private readonly IHubContext<ChatHub> _hubContext;

        public ChatController(MeadowDbContext context, ILogger<ChatController> logger, IHubContext<ChatHub> hubContext)
        {
            _context = context;
            _logger = logger;
            _hubContext = hubContext;
        }

        private long GetUserId()
        {
            var userIdClaim = User.FindFirst("userId")?.Value
                           ?? User.FindFirst("sub")?.Value
                           ?? User.FindFirst(ClaimTypes.NameIdentifier)?.Value;

            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }


        [HttpGet("chats")]
        public async Task<IActionResult> GetUserChats()
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var blockedUserIds = await _context.UserBlocks
                    .Where(b => b.BlockerId == userId || b.BlockedId == userId)
                    .Select(b => b.BlockerId == userId ? b.BlockedId : b.BlockerId)
                    .Distinct()
                    .ToListAsync();

                var chats = await _context.ChatParticipants
                    .Where(cp => cp.UserId == userId && cp.LeftAt == null)
                    .Include(cp => cp.Chat)
                        .ThenInclude(c => c.Participants)
                        .ThenInclude(p => p.User)
                    .Include(cp => cp.Chat)
                        .ThenInclude(c => c.Messages)
                    .Select(cp => new
                    {
                        chatId = cp.Chat.ChatId,
                        chatType = cp.Chat.ChatType,
                        chatName = cp.Chat.ChatType == "Group"
                            ? cp.Chat.ChatName
                            : cp.Chat.Participants
                                .Where(p => p.UserId != userId && p.LeftAt == null)
                                .Select(p => p.User.FirstName + " " + p.User.LastName)
                                .FirstOrDefault(),
                        chatImageUrl = cp.Chat.ChatType == "Group"
                            ? cp.Chat.ChatImageUrl
                            : cp.Chat.Participants
                                .Where(p => p.UserId != userId && p.LeftAt == null)
                                .Select(p => p.User.Picture)
                                .FirstOrDefault(),
                        lastMessage = cp.Chat.Messages
                            .OrderByDescending(m => m.SentAt)
                            .Select(m => m.MessageContent)
                            .FirstOrDefault(),
                        lastMessageTime = cp.Chat.LastMessageAt,
                        unreadCount = cp.Chat.Messages
                            .Where(m => m.SenderId != userId &&
                                   (cp.LastReadMessageId == null || m.MessageId > cp.LastReadMessageId))
                            .Count(),
                        isOnline = cp.Chat.ChatType == "Private"
                            ? cp.Chat.Participants
                                .Where(p => p.UserId != userId)
                                .Select(p => p.User.IsOnline ?? false)
                                .FirstOrDefault()
                            : false,
                        recipientUserId = cp.Chat.ChatType == "Private"
                            ? cp.Chat.Participants
                                .Where(p => p.UserId != userId && p.LeftAt == null)
                                .Select(p => p.UserId)
                                .FirstOrDefault()
                            : 0,
                        lastMessageSenderId = cp.Chat.Messages
                                .OrderByDescending(m => m.SentAt)
                                .Select(m => m.SenderId)
                                .FirstOrDefault()
                    })
                    .OrderByDescending(c => c.lastMessageTime)
                    .ToListAsync();

                var filteredChats = chats
                    .Where(c => c.chatType != "Private" ||
                               !blockedUserIds.Contains(c.recipientUserId))
                    .ToList();

                return Ok(filteredChats);
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error fetching user chats");
                return StatusCode(500, "Error fetching chats");
            }
        }

        [HttpGet("{chatId}/messages")]
        public async Task<IActionResult> GetChatMessages(long chatId, [FromQuery] int page = 1, [FromQuery] int pageSize = 50)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var isParticipant = await _context.ChatParticipants
                    .AnyAsync(cp => cp.ChatId == chatId && cp.UserId == userId && cp.LeftAt == null);

                if (!isParticipant)
                    return Forbid("You are not a participant of this chat");

                var totalMessages = await _context.Messages
                    .Where(m => m.ChatId == chatId && !m.IsDeleted)
                    .CountAsync();

                var messages = await _context.Messages
                    .Where(m => m.ChatId == chatId && !m.IsDeleted)
                    .Include(m => m.Sender)
                    .Include(m => m.ReadReceipts)
                    .OrderByDescending(m => m.SentAt)
                    .Skip((page - 1) * pageSize)
                    .Take(pageSize)
                    .Select(m => new
                    {
                        messageId = m.MessageId,
                        chatId = m.ChatId,
                        senderId = m.SenderId,
                        senderName = m.Sender.FirstName + " " + m.Sender.LastName,
                        senderImage = m.Sender.Picture,
                        content = m.MessageContent,
                        sentAt = m.SentAt,
                        messageType = m.MessageType,
                        isRead = m.SenderId == userId
                            ? m.ReadReceipts.Any(rr => rr.UserId != userId)
                            : m.ReadReceipts.Any(rr => rr.UserId == userId),
                        isSentByMe = m.SenderId == userId
                    })
                    .ToListAsync();

                messages.Reverse();

                return Ok(new
                {
                    messages,
                    totalCount = totalMessages,
                    page,
                    pageSize,
                    totalPages = (int)Math.Ceiling(totalMessages / (double)pageSize)
                });
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error fetching messages for chat {ChatId}", chatId);
                return StatusCode(500, "Error fetching messages");
            }
        }

        [HttpGet("{chatId}/details")]
        public async Task<IActionResult> GetChatDetails(long chatId)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var chat = await _context.Chats
                    .Where(c => c.ChatId == chatId)
                    .Include(c => c.Participants)
                        .ThenInclude(p => p.User)
                    .FirstOrDefaultAsync();

                if (chat == null)
                    return NotFound("Chat not found");

                var isParticipant = chat.Participants.Any(p => p.UserId == userId && p.LeftAt == null);
                if (!isParticipant)
                    return Forbid("You are not a participant of this chat");

                var chatDetails = new
                {
                    chatId = chat.ChatId,
                    chatType = chat.ChatType,
                    chatName = chat.ChatName,
                    chatImageUrl = chat.ChatImageUrl,
                    createdAt = chat.CreatedAt,
                    lastMessageAt = chat.LastMessageAt,
                    participants = chat.Participants
                        .Where(p => p.LeftAt == null)
                        .Select(p => new
                        {
                            userId = p.UserId,
                            firstName = p.User.FirstName,
                            lastName = p.User.LastName,
                            email = p.User.Email,
                            picture = p.User.Picture,
                            isOnline = p.User.IsOnline ?? false,
                            lastSeenAt = p.User.LastSeenAt,
                            isAdmin = p.IsAdmin
                        })
                        .ToList()
                };

                return Ok(chatDetails);
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error fetching chat details for {ChatId}", chatId);
                return StatusCode(500, "Error fetching chat details");
            }
        }

        [HttpPost("create-private")]
        public async Task<IActionResult> CreatePrivateChat([FromBody] CreatePrivateChatRequest request)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                // Check if chat already exists
                var existingChat = await _context.Chats
                    .Where(c => c.ChatType == "Private")
                    .Where(c => _context.ChatParticipants
                        .Count(cp => cp.ChatId == c.ChatId &&
                               (cp.UserId == userId || cp.UserId == request.RecipientUserId) &&
                               cp.LeftAt == null) == 2)
                    .FirstOrDefaultAsync();

                if (existingChat != null)
                {
                    return Ok(new { chatId = existingChat.ChatId, existed = true });
                }

                // Create new chat
                var chat = new Chat
                {
                    ChatType = "Private",
                    CreatedBy = (int)userId,
                    CreatedAt = DateTime.UtcNow,
                    LastMessageAt = DateTime.UtcNow,
                    IsActive = true
                };

                _context.Chats.Add(chat);
                await _context.SaveChangesAsync();

                // Add participants
                _context.ChatParticipants.AddRange(
                    new ChatParticipant { ChatId = chat.ChatId, UserId = userId, JoinedAt = DateTime.UtcNow },
                    new ChatParticipant { ChatId = chat.ChatId, UserId = request.RecipientUserId, JoinedAt = DateTime.UtcNow }
                );

                await _context.SaveChangesAsync();

                var creator = await _context.Users.FindAsync(userId);
                if (creator != null)
                {
                    await _hubContext.Clients.User(request.RecipientUserId.ToString())
                        .SendAsync("PrivateChatCreated", JsonHelper.Serialize(new
                        {
                            chatId = chat.ChatId,
                            chatType = "Private",
                            createdBy = userId,
                            createdByName = creator.FirstName + " " + creator.LastName,
                            createdByImage = creator.Picture,
                            createdAt = chat.CreatedAt
                        }));

                    await _hubContext.Clients.User(userId.ToString())
                        .SendAsync("PrivateChatCreated", JsonHelper.Serialize(new
                        {
                            chatId = chat.ChatId,
                            chatType = "Private",
                            createdBy = userId,
                            createdByName = creator.FirstName + " " + creator.LastName,
                            createdByImage = creator.Picture,
                            createdAt = chat.CreatedAt
                        }));
                }

                return Ok(new { chatId = chat.ChatId, existed = false });
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error creating private chat");
                return StatusCode(500, "Error creating chat");
            }
        }

        [HttpPost("create-group")]
        public async Task<IActionResult> CreateGroupChat([FromBody] CreateGroupChatRequest request)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                // Validate request
                if (string.IsNullOrWhiteSpace(request.GroupName))
                {
                    return BadRequest("Group name is required");
                }

                if (request.ParticipantUserIds == null || request.ParticipantUserIds.Count < 2)
                {
                    return BadRequest("At least 2 participants are required");
                }

                // Make sure creator is in the participants list
                var allParticipants = request.ParticipantUserIds.ToHashSet();
                allParticipants.Add(userId);

                // Create new group chat
                var chat = new Chat
                {
                    ChatType = "Group",
                    ChatName = request.GroupName,
                    ChatImageUrl = "/images/group.jpg",
                    CreatedBy = (int)userId,
                    CreatedAt = DateTime.UtcNow,
                    LastMessageAt = DateTime.UtcNow,
                    IsActive = true
                };

                _context.Chats.Add(chat);
                await _context.SaveChangesAsync();

                // Add all participants (creator is admin)
                var participants = allParticipants.Select(participantId => new ChatParticipant
                {
                    ChatId = chat.ChatId,
                    UserId = participantId,
                    JoinedAt = DateTime.UtcNow,
                    IsAdmin = participantId == userId // Creator is admin
                }).ToList();

                _context.ChatParticipants.AddRange(participants);
                await _context.SaveChangesAsync();

                // Notify all participants via SignalR
                foreach (var participantId in allParticipants)
                {
                    await _hubContext.Clients.User(participantId.ToString())
                        .SendAsync("GroupCreated", JsonHelper.Serialize(new
                        {
                            chatId = chat.ChatId,
                            chatName = chat.ChatName,
                            chatImageUrl = chat.ChatImageUrl,
                            createdBy = userId,
                            createdAt = chat.CreatedAt
                        }));
                }

                return Ok(new
                {
                    chatId = chat.ChatId,
                    chatName = chat.ChatName,
                    participantCount = allParticipants.Count
                });
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error creating group chat");
                return StatusCode(500, "Error creating group chat");
            }
        }


        [HttpGet("search-users")]
        public async Task<IActionResult> SearchUsers([FromQuery] string query)
        {
            var userId = GetUserId();
            if (userId == 0) return Unauthorized();

            try
            {
                var users = await _context.Users
                    .Where(u => u.Id != userId &&
                           (u.FirstName.Contains(query) ||
                            u.LastName.Contains(query) ||
                            u.Email.Contains(query)))
                    .Select(u => new
                    {
                        userId = u.Id,
                        firstName = u.FirstName,
                        lastName = u.LastName,
                        email = u.Email,
                        picture = u.Picture,
                        city = u.City,
                        studyLevel = u.StudyLevel,
                        isOnline = u.IsOnline ?? false
                    })
                    .Take(20)
                    .ToListAsync();

                return Ok(users);
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error searching users");
                return StatusCode(500, "Error searching users");
            }
        }
    }

    public class CreatePrivateChatRequest
    {
        public long RecipientUserId { get; set; }
    }
}