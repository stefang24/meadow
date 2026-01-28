using Meadow.Common.Helpers.JsonHelper;
using Meadow.Context;
using Meadow.Models.Entities;
using Meadow.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;
using Microsoft.EntityFrameworkCore;
using System.Collections.Concurrent;
using System.Text.Json;

namespace Meadow.Hubs
{
    [Authorize]
    public class ChatHub : Hub
    {
        private readonly MeadowDbContext _context;
        private readonly ILogger<ChatHub> _logger;
        private readonly FirebaseService _firebaseService;

        private static readonly ConcurrentDictionary<long, HashSet<string>> _userConnections = new();

        public ChatHub(MeadowDbContext context, ILogger<ChatHub> logger, FirebaseService firebaseService)
        {
            _context = context;
            _logger = logger;
            _firebaseService = firebaseService;
        }

        public override async Task OnConnectedAsync()
        {
            var userId = GetUserId();
            var connectionId = Context.ConnectionId;
            var deviceType = Context.GetHttpContext()?.Request.Headers["DeviceType"].ToString() ?? "Unknown";
            var deviceId = Context.GetHttpContext()?.Request.Headers["DeviceId"].ToString();

            if (userId > 0)
            {

                var userConnection = new UserConnection
                {
                    ConnectionId = connectionId,
                    UserId = userId,
                    DeviceType = deviceType,
                    DeviceId = deviceId,
                    ConnectedAt = DateTime.UtcNow,
                    LastActivityAt = DateTime.UtcNow
                };

                _context.UserConnections.Add(userConnection);

                var user = await _context.Users.FindAsync(userId);
                if (user != null)
                {
                    user.IsOnline = true;
                    user.LastSeenAt = DateTime.UtcNow;
                }

                await _context.SaveChangesAsync();

                _userConnections.AddOrUpdate(
                    userId,
                    new HashSet<string> { connectionId },
                    (key, existingSet) =>
                    {
                        existingSet.Add(connectionId);
                        return existingSet;
                    }
                );

                await AddUserToTheirGroups(userId);

                await NotifyContactsUserOnline(userId);

                _logger.LogInformation($"User {userId} connected with ConnectionId {connectionId}");
            }

            await base.OnConnectedAsync();
        }

        public override async Task OnDisconnectedAsync(Exception exception)
        {
            var userId = GetUserId();
            var connectionId = Context.ConnectionId;

            if (userId > 0)
            {
                var connection = await _context.UserConnections
                    .FirstOrDefaultAsync(c => c.ConnectionId == connectionId);

                if (connection != null)
                {
                    _context.UserConnections.Remove(connection);
                    await _context.SaveChangesAsync();
                }

                if (_userConnections.TryGetValue(userId, out var connections))
                {
                    connections.Remove(connectionId);

                    if (connections.Count == 0)
                    {
                        _userConnections.TryRemove(userId, out _);

                        await NotifyContactsUserOffline(userId);
                    }
                }

                _logger.LogInformation($"User {userId} disconnected from ConnectionId {connectionId}");
            }

            await base.OnDisconnectedAsync(exception);
        }
        public async Task SendPrivateMessage(long recipientUserId, string messageContent)
        {
            var senderId = GetUserId();

            var isBlocked = await _context.UserBlocks
                .AnyAsync(b => (b.BlockerId == senderId && b.BlockedId == recipientUserId) ||
                              (b.BlockerId == recipientUserId && b.BlockedId == senderId));

            if (isBlocked)
            {
                await Clients.Caller.SendAsync("Error", "Cannot send message to this user");
                _logger.LogWarning($"User {senderId} tried to message blocked user {recipientUserId}");
                return;
            }

            if (senderId <= 0) return;

            var chat = await GetOrCreatePrivateChat(senderId, recipientUserId);

            var message = new Message
            {
                ChatId = chat.ChatId,
                SenderId = senderId,
                MessageContent = messageContent,
                MessageType = "Text",
                SentAt = DateTime.UtcNow
            };

            _context.Messages.Add(message);

            chat.LastMessageAt = DateTime.UtcNow;

            await _context.SaveChangesAsync();

            var sender = await _context.Users.FindAsync(senderId);

            var messageDto = new
            {
                messageId = message.MessageId,
                chatId = chat.ChatId,
                senderId = senderId,
                senderName = sender.FirstName + " " + sender.LastName,
                senderImage = sender.Picture,
                content = messageContent,
                sentAt = message.SentAt,
                messageType = message.MessageType
            };

            var jsonMessage = JsonHelper.Serialize(messageDto);

            await SendToUserAllDevices(senderId, "ReceiveMessage", jsonMessage);

            await SendToUserAllDevices(recipientUserId, "ReceiveMessage", jsonMessage);

            var recipientId = recipientUserId;
            var senderName = $"{sender.FirstName} {sender.LastName}";
            var senderUserId = Context.UserIdentifier;

            await _firebaseService.SendNotificationToUser(
                recipientId,
                title: sender.FirstName + " " + sender.LastName,
                body: messageContent,     
                data: null
            );
        }

        public async Task SendGroupMessage(long chatId, string messageContent)
        {
            var senderId = GetUserId();

            if (senderId <= 0) return;

            var isParticipant = await _context.ChatParticipants
                .AnyAsync(cp => cp.ChatId == chatId && cp.UserId == senderId && cp.LeftAt == null);

            if (!isParticipant)
            {
                await Clients.Caller.SendAsync("Error", "You are not a member of this chat");
                return;
            }

            var message = new Message
            {
                ChatId = chatId,
                SenderId = senderId,
                MessageContent = messageContent,
                MessageType = "Text",
                SentAt = DateTime.UtcNow
            };

            _context.Messages.Add(message);

            var chat = await _context.Chats.FindAsync(chatId);
            if (chat != null)
            {
                chat.LastMessageAt = DateTime.UtcNow;
            }

            await _context.SaveChangesAsync();

            var sender = await _context.Users.FindAsync(senderId);

            var messageDto = new
            {
                messageId = message.MessageId,
                chatId = chatId,
                senderId = senderId,
                senderName = sender.FirstName + " " + sender.LastName,
                senderImage = sender.Picture,
                content = messageContent,
                sentAt = message.SentAt,
                messageType = message.MessageType
            };

            await Clients.Group($"Chat_{chatId}").SendAsync("ReceiveMessage", JsonHelper.Serialize(messageDto));

            var senderName = $"{sender.FirstName} {sender.LastName}";

            // Uzmi sve učesnike koji nisu sender i nisu napustili chat
            var participants = await _context.ChatParticipants
                .Where(cp => cp.ChatId == chatId
                    && cp.UserId != senderId
                    && cp.LeftAt == null)
                .Select(cp => cp.UserId)
                .ToListAsync();

            Console.WriteLine("participants");
            foreach (var item in participants)
            {
                Console.WriteLine(item);
            }

            // Filtriraj korisnike koji su blokirali pošiljaoca
            var usersWhoBlockedSender = await _context.UserBlocks
                .Where(bu => bu.BlockerId != senderId && bu.BlockedId == senderId && participants.Contains(bu.BlockerId))
                .Select(bu => bu.BlockerId)
                .ToListAsync();

            Console.WriteLine("usersWhoBlockedSender");
            foreach (var item in usersWhoBlockedSender)
            {
                Console.WriteLine(item);
            }

            // Ukloni korisnike koji su blokirali pošiljaoca
            var participantsToNotify = participants.Except(usersWhoBlockedSender).ToList();

            Console.WriteLine("participantsToNotify");
            foreach (var item in participantsToNotify)
            {
                Console.WriteLine(item);
            }

            if (participantsToNotify.Any())
            {
                string notificationTitle = chat?.ChatName ?? "Group Chat";
                string notificationBody = $"{senderName}: {messageContent}";

                if (notificationBody.Length > 100)
                {
                    notificationBody = notificationBody.Substring(0, 97) + "...";
                }

                await _firebaseService.SendNotificationToMultipleUsers(
                    participantsToNotify,
                    title: notificationTitle,
                    body: notificationBody,
                    data: null
                );

                _logger.LogInformation(
                    $"Push notifications sent to {participantsToNotify.Count} group members for chat {chatId}"
                );
            }
        }

        public async Task CreateGroupChat(string groupName, List<long> participantUserIds)
        {
            var creatorId = GetUserId();

            if (creatorId <= 0) return;

            var chat = new Chat
            {
                ChatType = "Group",
                ChatName = groupName,
                CreatedBy = creatorId,
                CreatedAt = DateTime.UtcNow,
                LastMessageAt = DateTime.UtcNow,
                IsActive = true
            };

            _context.Chats.Add(chat);
            await _context.SaveChangesAsync();

            var creatorParticipant = new ChatParticipant
            {
                ChatId = chat.ChatId,
                UserId = creatorId,
                JoinedAt = DateTime.UtcNow,
                IsAdmin = true
            };
            _context.ChatParticipants.Add(creatorParticipant);

            foreach (var userId in participantUserIds.Distinct())
            {
                if (userId != creatorId)
                {
                    var participant = new ChatParticipant
                    {
                        ChatId = chat.ChatId,
                        UserId = userId,
                        JoinedAt = DateTime.UtcNow,
                        IsAdmin = false
                    };
                    _context.ChatParticipants.Add(participant);
                }
            }

            await _context.SaveChangesAsync();

            var allParticipantIds = new List<long> { creatorId };
            allParticipantIds.AddRange(participantUserIds);

            foreach (var userId in allParticipantIds.Distinct())
            {
                await AddUserToGroup(userId, chat.ChatId);

                await SendToUserAllDevices(userId, "GroupCreated", JsonHelper.Serialize(new { chatId = chat.ChatId, chatName = groupName }));
            }
        }

        public async Task AddParticipantsToGroup(long chatId, List<long> userIds)
        {
            var requesterId = GetUserId();

            var isAdmin = await _context.ChatParticipants
                .AnyAsync(cp => cp.ChatId == chatId && cp.UserId == requesterId && cp.IsAdmin);

            if (!isAdmin)
            {
                await Clients.Caller.SendAsync("Error", "Only admins can add participants");
                return;
            }

            foreach (var userId in userIds.Distinct())
            {
                var existing = await _context.ChatParticipants
                    .FirstOrDefaultAsync(cp => cp.ChatId == chatId && cp.UserId == userId);

                if (existing == null)
                {
                    var participant = new ChatParticipant
                    {
                        ChatId = chatId,
                        UserId = userId,
                        JoinedAt = DateTime.UtcNow
                    };
                    _context.ChatParticipants.Add(participant);
                }
                else if (existing.LeftAt != null)
                {
                    existing.LeftAt = null;
                    existing.JoinedAt = DateTime.UtcNow;
                }
            }

            await _context.SaveChangesAsync();

            foreach (var userId in userIds.Distinct())
            {
                await AddUserToGroup(userId, chatId);

                var chat = await _context.Chats.FindAsync(chatId);
                await SendToUserAllDevices(userId, "AddedToGroup", JsonHelper.Serialize(new { chatId, chatName = chat.ChatName }));
            }

            await Clients.Group($"Chat_{chatId}").SendAsync("ParticipantsAdded", JsonHelper.Serialize(new { chatId, userIds }));
        }

        public async Task LeaveGroup(long chatId)
        {
            var userId = GetUserId();

            var participant = await _context.ChatParticipants
                .FirstOrDefaultAsync(cp => cp.ChatId == chatId && cp.UserId == userId);

            if (participant != null)
            {
                participant.LeftAt = DateTime.UtcNow;
                await _context.SaveChangesAsync();

                await RemoveUserFromGroup(userId, chatId);

                await Clients.Group($"Chat_{chatId}").SendAsync("ParticipantLeft", JsonHelper.Serialize(new { chatId, userId }));
            }
        }

        public async Task UserTyping(long chatId)
        {
            var userId = GetUserId();
            var user = await _context.Users.FindAsync(userId);

            await Clients.OthersInGroup($"Chat_{chatId}").SendAsync("UserTyping", JsonHelper.Serialize(new
            {
                chatId,
                userId,
                userName = user?.FirstName  + " " + user?.LastName
            }));
        }

        public async Task UserStoppedTyping(long chatId)
        {
            var userId = GetUserId();

            await Clients.OthersInGroup($"Chat_{chatId}").SendAsync("UserStoppedTyping", JsonHelper.Serialize(new { chatId, userId }));
        }

        public async Task MarkMessageAsRead(long messageId)
        {
            var userId = GetUserId();

            var existing = await _context.MessageReadReceipts
                .FirstOrDefaultAsync(r => r.MessageId == messageId && r.UserId == userId);

            if (existing == null)
            {
                var receipt = new MessageReadReceipt
                {
                    MessageId = messageId,
                    UserId = userId,
                    ReadAt = DateTime.UtcNow
                };
                _context.MessageReadReceipts.Add(receipt);
                await _context.SaveChangesAsync();

                var message = await _context.Messages.FindAsync(messageId);
                if (message != null)
                {
                    await SendToUserAllDevices(message.SenderId, "MessageRead", JsonHelper.Serialize( new
                    {
                        messageId,
                        chatId = message.ChatId,
                        userId,
                        readAt = receipt.ReadAt
                    }));

                    var participant = await _context.ChatParticipants
                        .FirstOrDefaultAsync(cp => cp.ChatId == message.ChatId && cp.UserId == userId);

                    if (participant != null && (participant.LastReadMessageId == null || participant.LastReadMessageId < messageId))
                    {
                        participant.LastReadMessageId = messageId;
                        await _context.SaveChangesAsync();
                    }
                }
            }
        }

        private async Task AddUserToTheirGroups(long userId)
        {
            var chatIds = await _context.ChatParticipants
                .Where(cp => cp.UserId == userId && cp.LeftAt == null)
                .Select(cp => cp.ChatId)
                .ToListAsync();

            if (_userConnections.TryGetValue(userId, out var connections))
            {
                foreach (var connectionId in connections)
                {
                    foreach (var chatId in chatIds)
                    {
                        await Groups.AddToGroupAsync(connectionId, $"Chat_{chatId}");
                    }
                }
            }
        }

        private async Task AddUserToGroup(long userId, long chatId)
        {
            if (_userConnections.TryGetValue(userId, out var connections))
            {
                foreach (var connectionId in connections)
                {
                    await Groups.AddToGroupAsync(connectionId, $"Chat_{chatId}");
                }
            }
        }

        private async Task RemoveUserFromGroup(long userId, long chatId)
        {
            if (_userConnections.TryGetValue(userId, out var connections))
            {
                foreach (var connectionId in connections)
                {
                    await Groups.RemoveFromGroupAsync(connectionId, $"Chat_{chatId}");
                }
            }
        }

        private async Task SendToUserAllDevices(long userId, string method, object data)
        {
            if (_userConnections.TryGetValue(userId, out var connections))
            {
                foreach (var connectionId in connections)
                {
                    await Clients.Client(connectionId).SendAsync(method, data);
                }
            }
        }

        private async Task<Chat> GetOrCreatePrivateChat(long user1Id, long user2Id)
        {
            var existingChat = await _context.Chats
                .Where(c => c.ChatType == "Private")
                .Where(c => _context.ChatParticipants
                    .Count(cp => cp.ChatId == c.ChatId && (cp.UserId == user1Id || cp.UserId == user2Id) && cp.LeftAt == null) == 2)
                .FirstOrDefaultAsync();

            if (existingChat != null)
                return existingChat;

            var chat = new Chat
            {
                ChatType = "Private",
                CreatedBy = user1Id,
                CreatedAt = DateTime.UtcNow,
                LastMessageAt = DateTime.UtcNow,
                IsActive = true
            };

            _context.Chats.Add(chat);
            await _context.SaveChangesAsync();

            _context.ChatParticipants.AddRange(
                new ChatParticipant { ChatId = chat.ChatId, UserId = user1Id, JoinedAt = DateTime.UtcNow },
                new ChatParticipant { ChatId = chat.ChatId, UserId = user2Id, JoinedAt = DateTime.UtcNow }
            );

            await _context.SaveChangesAsync();

            await AddUserToGroup(user1Id, chat.ChatId);
            await AddUserToGroup(user2Id, chat.ChatId);

            return chat;
        }

        private async Task NotifyContactsUserOnline(long userId)
        {
            var contactIds = await _context.ChatParticipants
                .Where(cp => cp.Chat.ChatType == "Private" &&
                             cp.Chat.Participants.Any(p => p.UserId == userId && p.LeftAt == null))
                .SelectMany(cp => cp.Chat.Participants
                    .Where(p => p.UserId != userId && p.LeftAt == null)
                    .Select(p => p.UserId))
                .Distinct()
                .ToListAsync();

            var onlineData = JsonHelper.Serialize(new { userId });

            foreach (var contactId in contactIds)
            {
                await SendToUserAllDevices(contactId, "UserOnline", onlineData);
            }
        }

        private async Task NotifyContactsUserOffline(long userId)
        {
            var contactIds = await _context.ChatParticipants
                .Where(cp => cp.Chat.ChatType == "Private" &&
                             cp.Chat.Participants.Any(p => p.UserId == userId && p.LeftAt == null))
                .SelectMany(cp => cp.Chat.Participants
                    .Where(p => p.UserId != userId && p.LeftAt == null)
                    .Select(p => p.UserId))
                .Distinct()
                .ToListAsync();

            var user = await _context.Users.FindAsync(userId);
            if (user != null)
            {
                user.IsOnline = false;
                user.LastSeenAt = DateTime.UtcNow;
                await _context.SaveChangesAsync();
            }

            var offlineData = JsonHelper.Serialize(new
            {
                userId,
                lastSeenAt = user?.LastSeenAt
            });

            foreach (var contactId in contactIds)
            {
                await SendToUserAllDevices(contactId, "UserOffline", offlineData);
            }

            Console.WriteLine($"User {userId} is now offline. Notified {contactIds.Count} contacts.");
        }

        private long GetUserId()
        {
            var userIdClaim = Context.User?.FindFirst("userId")?.Value
                           ?? Context.User?.FindFirst("sub")?.Value
                           ?? Context.User?.FindFirst("http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier")?.Value;

            return long.TryParse(userIdClaim, out var userId) ? userId : 0;
        }

        // U ChatHub.cs dodaj ovo:
        public static IEnumerable<string> GetConnections(long userId)
        {
            return _userConnections.TryGetValue(userId, out var connections)
                ? connections
                : Enumerable.Empty<string>();
        }
    }
}