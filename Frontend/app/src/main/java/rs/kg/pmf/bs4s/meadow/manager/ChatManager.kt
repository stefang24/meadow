package rs.kg.pmf.bs4s.meadow.manager

import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.HubConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.reactivex.Single
data class ChatMessage(
    val messageId: Long,
    val chatId: Long,
    val senderId: Long,
    val senderName: String,
    val senderImage: String?,
    val content: String,
    val sentAt: String,
    val messageType: String
)

data class Chat(
    val chatId: Long,
    val chatType: String,
    val chatName: String?,
    val chatImageUrl: String?,
    val lastMessageAt: String?,
    val unreadCount: Int = 0
)

data class ChatParticipant(
    val userId: Long,
    val username: String,
    val displayName: String?,
    val profilePictureUrl: String?,
    val isOnline: Boolean,
    val lastSeenAt: String?
)

class ChatManager(private val baseUrl: String, private val authToken: String) {

    private var hubConnection: HubConnection? = null
    private val gson = Gson()

    // Callbacks
    private var onMessageReceived: ((ChatMessage) -> Unit)? = null
    private var onUserTyping: ((chatId: Int, userId: Int, userName: String) -> Unit)? = null
    private var onUserStoppedTyping: ((chatId: Int, userId: Int) -> Unit)? = null
    private var onMessageRead: ((messageId: Int, userId: Int, readAt: String) -> Unit)? = null
    private var onUserOnline: ((userId: Int) -> Unit)? = null
    private var onUserOffline: ((userId: Int, lastSeenAt: String?) -> Unit)? = null
    private var onGroupCreated: ((chatId: Int, chatName: String) -> Unit)? = null
    private var onAddedToGroup: ((chatId: Int, chatName: String) -> Unit)? = null
    private var onParticipantLeft: ((chatId: Int, userId: Int) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    fun connect(
        deviceType: String = "Android",
        deviceId: String,
        onConnected: () -> Unit
    ) {
        hubConnection = HubConnectionBuilder.create("$baseUrl/chatHub")
            .withAccessTokenProvider(io.reactivex.rxjava3.core.Single.defer {
                io.reactivex.rxjava3.core.Single.just(authToken)
            })
            .withHeader("DeviceType", deviceType)
            .withHeader("DeviceId", deviceId)
            .build()

        setupEventHandlers()

        // Start connection
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.start()?.blockingAwait()
                withContext(Dispatchers.Main) {
                    onConnected()
                    Log.d("ChatManager", "Connected to SignalR")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError?.invoke(e.message ?: "Connection failed")
                    Log.e("ChatManager", "Connection failed", e)
                }
            }
        }
    }

    private fun setupEventHandlers() {
        // Receive message
        hubConnection?.on("ReceiveMessage", { messageJson: String ->
            try {
                val message = gson.fromJson(messageJson, ChatMessage::class.java)
                CoroutineScope(Dispatchers.Main).launch {
                    onMessageReceived?.invoke(message)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing message", e)
            }
        }, String::class.java)

        // User typing
        hubConnection?.on("UserTyping", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toInt()
                val userId = (data["userId"] as Double).toInt()
                val userName = data["userName"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onUserTyping?.invoke(chatId, userId, userName)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing typing event", e)
            }
        }, String::class.java)

        // User stopped typing
        hubConnection?.on("UserStoppedTyping", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toInt()
                val userId = (data["userId"] as Double).toInt()

                CoroutineScope(Dispatchers.Main).launch {
                    onUserStoppedTyping?.invoke(chatId, userId)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing stopped typing event", e)
            }
        }, String::class.java)

        // Message read
        hubConnection?.on("MessageRead", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val messageId = (data["messageId"] as Double).toInt()
                val userId = (data["userId"] as Double).toInt()
                val readAt = data["readAt"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onMessageRead?.invoke(messageId, userId, readAt)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing message read event", e)
            }
        }, String::class.java)

        // User online
        hubConnection?.on("UserOnline", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val userId = (data["userId"] as Double).toInt()

                CoroutineScope(Dispatchers.Main).launch {
                    onUserOnline?.invoke(userId)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing user online event", e)
            }
        }, String::class.java)

        // User offline
        hubConnection?.on("UserOffline", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val userId = (data["userId"] as Double).toInt()
                val lastSeenAt = data["lastSeenAt"] as? String

                CoroutineScope(Dispatchers.Main).launch {
                    onUserOffline?.invoke(userId, lastSeenAt)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing user offline event", e)
            }
        }, String::class.java)

        // Group created
        hubConnection?.on("GroupCreated", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toInt()
                val chatName = data["chatName"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onGroupCreated?.invoke(chatId, chatName)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing group created event", e)
            }
        }, String::class.java)

        // Added to group
        hubConnection?.on("AddedToGroup", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toInt()
                val chatName = data["chatName"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onAddedToGroup?.invoke(chatId, chatName)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing added to group event", e)
            }
        }, String::class.java)

        // Participant left
        hubConnection?.on("ParticipantLeft", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toInt()
                val userId = (data["userId"] as Double).toInt()

                CoroutineScope(Dispatchers.Main).launch {
                    onParticipantLeft?.invoke(chatId, userId)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing participant left event", e)
            }
        }, String::class.java)

        // Error
        hubConnection?.on("Error", { errorMessage: String ->
            CoroutineScope(Dispatchers.Main).launch {
                onError?.invoke(errorMessage)
            }
        }, String::class.java)
    }

    fun sendPrivateMessage(recipientUserId: Int, messageContent: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("SendPrivateMessage", recipientUserId, messageContent)
                Log.d("ChatManager", "Private message sent to user $recipientUserId")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send private message", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to send message: ${e.message}")
                }
            }
        }
    }

    fun sendGroupMessage(chatId: Int, messageContent: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("SendGroupMessage", chatId, messageContent)
                Log.d("ChatManager", "Group message sent to chat $chatId")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send group message", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to send message: ${e.message}")
                }
            }
        }
    }

    fun createGroupChat(groupName: String, participantUserIds: List<Int>) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("CreateGroupChat", groupName, participantUserIds)
                Log.d("ChatManager", "Group chat created: $groupName")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to create group", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to create group: ${e.message}")
                }
            }
        }
    }

    fun addParticipantsToGroup(chatId: Int, userIds: List<Int>) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("AddParticipantsToGroup", chatId, userIds)
                Log.d("ChatManager", "Participants added to chat $chatId")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to add participants", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to add participants: ${e.message}")
                }
            }
        }
    }

    fun leaveGroup(chatId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("LeaveGroup", chatId)
                Log.d("ChatManager", "Left chat $chatId")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to leave group", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to leave group: ${e.message}")
                }
            }
        }
    }

    fun notifyTyping(chatId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("UserTyping", chatId)
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send typing notification", e)
            }
        }
    }

    fun notifyStoppedTyping(chatId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("UserStoppedTyping", chatId)
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send stopped typing notification", e)
            }
        }
    }

    fun markMessageAsRead(messageId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("MarkMessageAsRead", messageId)
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to mark message as read", e)
            }
        }
    }


    fun setOnMessageReceived(callback: (ChatMessage) -> Unit) {
        onMessageReceived = callback
    }

    fun setOnUserTyping(callback: (chatId: Int, userId: Int, userName: String) -> Unit) {
        onUserTyping = callback
    }

    fun setOnUserStoppedTyping(callback: (chatId: Int, userId: Int) -> Unit) {
        onUserStoppedTyping = callback
    }

    fun setOnMessageRead(callback: (messageId: Int, userId: Int, readAt: String) -> Unit) {
        onMessageRead = callback
    }

    fun setOnUserOnline(callback: (userId: Int) -> Unit) {
        onUserOnline = callback
    }

    fun setOnUserOffline(callback: (userId: Int, lastSeenAt: String?) -> Unit) {
        onUserOffline = callback
    }

    fun setOnGroupCreated(callback: (chatId: Int, chatName: String) -> Unit) {
        onGroupCreated = callback
    }

    fun setOnAddedToGroup(callback: (chatId: Int, chatName: String) -> Unit) {
        onAddedToGroup = callback
    }

    fun setOnParticipantLeft(callback: (chatId: Int, userId: Int) -> Unit) {
        onParticipantLeft = callback
    }

    fun setOnError(callback: (String) -> Unit) {
        onError = callback
    }

    fun disconnect() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.stop()?.blockingAwait()
                Log.d("ChatManager", "Disconnected from SignalR")
            } catch (e: Exception) {
                Log.e("ChatManager", "Error during disconnect", e)
            }
        }
    }

    fun isConnected(): Boolean {
        return hubConnection?.connectionState == HubConnectionState.CONNECTED
    }

    fun getConnectionState(): HubConnectionState? {
        return hubConnection?.connectionState
    }
}

/*
class ChatActivity : AppCompatActivity() {
    private lateinit var chatManager: ChatManager
    private var currentChatId: Int = 0
    private var currentChatType: String = "Private"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        // Get chat details from intent
        currentChatId = intent.getIntExtra("chatId", 0)
        currentChatType = intent.getStringExtra("chatType") ?: "Private"

        // Initialize ChatManager
        val authToken = getAuthToken() // Get from SharedPreferences or wherever you store it
        val deviceId = getDeviceId() // Unique device identifier

        chatManager = ChatManager("https://yourserver.com", authToken)

        // Set up callbacks
        setupChatCallbacks()

        // Connect
        chatManager.connect(
            deviceType = "Android",
            deviceId = deviceId,
            onConnected = {
                Toast.makeText(this, "Connected!", Toast.LENGTH_SHORT).show()
                loadMessages()
            }
        )

        // Send button
        btnSend.setOnClickListener {
            val message = etMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                if (currentChatType == "Private") {
                    val recipientId = intent.getIntExtra("recipientUserId", 0)
                    chatManager.sendPrivateMessage(recipientId, message)
                } else {
                    chatManager.sendGroupMessage(currentChatId, message)
                }
                etMessage.text.clear()
            }
        }

        // Typing indicator
        etMessage.addTextChangedListener(object : TextWatcher {
            private var typingTimer: Timer? = null

            override fun afterTextChanged(s: Editable?) {
                typingTimer?.cancel()

                if (!s.isNullOrEmpty()) {
                    chatManager.notifyTyping(currentChatId)

                    typingTimer = Timer().apply {
                        schedule(object : TimerTask() {
                            override fun run() {
                                chatManager.notifyStoppedTyping(currentChatId)
                            }
                        }, 2000)
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun setupChatCallbacks() {
        chatManager.setOnMessageReceived { message ->
            // Add message to RecyclerView
            addMessageToUI(message)

            // Mark as read if chat is open
            if (message.chatId == currentChatId) {
                chatManager.markMessageAsRead(message.messageId)
            }
        }

        chatManager.setOnUserTyping { chatId, userId, userName ->
            if (chatId == currentChatId) {
                showTypingIndicator("$userName is typing...")
            }
        }

        chatManager.setOnUserStoppedTyping { chatId, userId ->
            if (chatId == currentChatId) {
                hideTypingIndicator()
            }
        }

        chatManager.setOnMessageRead { messageId, userId, readAt ->
            updateMessageReadStatus(messageId, userId)
        }

        chatManager.setOnUserOnline { userId ->
            updateUserOnlineStatus(userId, true)
        }

        chatManager.setOnUserOffline { userId, lastSeenAt ->
            updateUserOnlineStatus(userId, false, lastSeenAt)
        }

        chatManager.setOnAddedToGroup { chatId, chatName ->
            Toast.makeText(this, "Added to $chatName", Toast.LENGTH_SHORT).show()
        }

        chatManager.setOnError { error ->
            Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        chatManager.disconnect()
    }

    private fun getAuthToken(): String {
        // Retrieve from SharedPreferences
        return ""
    }

    private fun getDeviceId(): String {
        // Generate or retrieve unique device ID
        return Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
    }
}
*/