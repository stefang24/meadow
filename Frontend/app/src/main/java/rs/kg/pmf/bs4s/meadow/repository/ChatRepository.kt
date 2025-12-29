package rs.kg.pmf.bs4s.meadow.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rs.kg.pmf.bs4s.meadow.Services.ChatApiService
import rs.kg.pmf.bs4s.meadow.Services.*

class ChatRepository(private val apiService: ChatApiService) {

    private val TAG = "ChatRepository"

    suspend fun getUserChats(): Result<List<ChatItemResponse>> {
        return withContext(Dispatchers.IO) {
            try {
                val chats = apiService.getUserChats()
                Log.d(TAG, "Fetched ${chats.size} chats")
                Result.success(chats)
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching chats", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getChatMessages(
        chatId: Long,
        page: Int = 1,
        pageSize: Int = 50
    ): Result<MessagesResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getChatMessages(chatId, page, pageSize)
                Log.d(TAG, "Fetched ${response.messages.size} messages for chat $chatId")
                Result.success(response)
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching messages for chat $chatId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getChatDetails(chatId: Long): Result<ChatDetailsResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val details = apiService.getChatDetails(chatId)
                Log.d(TAG, "Fetched details for chat $chatId")
                Result.success(details)
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching chat details", e)
                Result.failure(e)
            }
        }
    }

    suspend fun createPrivateChat(recipientUserId: Long): Result<CreateChatResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = CreatePrivateChatRequest(recipientUserId)
                val response = apiService.createPrivateChat(request)
                Log.d(TAG, "Created/Retrieved chat ${response.chatId}")
                Result.success(response)
            } catch (e: Exception) {
                Log.e(TAG, "Error creating private chat", e)
                Result.failure(e)
            }
        }
    }

    suspend fun searchUsers(query: String): Result<List<UserSearchResult>> {
        return withContext(Dispatchers.IO) {
            try {
                val users = apiService.searchUsers(query)
                Log.d(TAG, "Found ${users.size} users for query: $query")
                Result.success(users)
            } catch (e: Exception) {
                Log.e(TAG, "Error searching users", e)
                Result.failure(e)
            }
        }
    }
}