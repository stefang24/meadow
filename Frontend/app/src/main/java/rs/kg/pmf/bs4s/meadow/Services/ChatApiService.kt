package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.http.*
import rs.kg.pmf.bs4s.meadow.models.*

interface ChatApiService {

    @GET("api/chat/chats")
    suspend fun getUserChats(): List<ChatItemResponse>

    @GET("api/chat/{chatId}/messages")
    suspend fun getChatMessages(
        @Path("chatId") chatId: Long,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 50
    ): MessagesResponse

    @GET("api/chat/{chatId}/details")
    suspend fun getChatDetails(
        @Path("chatId") chatId: Long
    ): ChatDetailsResponse

    @POST("api/chat/create-private")
    suspend fun createPrivateChat(
        @Body request: CreatePrivateChatRequest
    ): CreateChatResponse

    @GET("api/chat/search-users")
    suspend fun searchUsers(
        @Query("query") query: String
    ): List<UserSearchResult>
}


data class ChatItemResponse(
    val chatId: Long,
    val chatType: String,
    val chatName: String?,
    val chatImageUrl: String?,
    val lastMessage: String?,
    val lastMessageTime: String?,
    val unreadCount: Int,
    val isOnline: Boolean,
    val recipientUserId: Long,
    val lastMessageSenderId: Long?
)

data class MessageResponse(
    val messageId: Long,
    val chatId: Long,
    val senderId: Long,
    val senderName: String,
    val senderImage: String?,
    val content: String,
    val sentAt: String,
    val messageType: String,
    val isRead: Boolean,
    val isSentByMe: Boolean
)

data class MessagesResponse(
    val messages: List<MessageResponse>,
    val totalCount: Int,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int
)

data class ParticipantResponse(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val picture: String?,
    val isOnline: Boolean,
    val lastSeenAt: String?,
    val isAdmin: Boolean
)

data class ChatDetailsResponse(
    val chatId: Long,
    val chatType: String,
    val chatName: String?,
    val chatImageUrl: String?,
    val createdAt: String,
    val lastMessageAt: String?,
    val participants: List<ParticipantResponse>
)

data class UserSearchResult(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val picture: String?,
    val city: String?,
    val studyLevel: String?,
    val isOnline: Boolean
)

data class CreateChatResponse(
    val chatId: Long,
    val existed: Boolean
)

// ================================================
// Request Models
// ================================================

data class CreatePrivateChatRequest(
    val recipientUserId: Long
)