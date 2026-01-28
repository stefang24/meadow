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
import io.reactivex.rxjava3.core.Single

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

class ChatManager(
    private val baseUrl: String,
    private val authTokenProvider: () -> String
) {
    private var hubConnection: HubConnection? = null
    private val gson = Gson()

    private var isReconnecting = false
    private var deviceType: String = "Android"
    private var deviceId: String = ""
    private var shouldAutoReconnect = true // Flag za auto-reconnect

    // Callbacks
    private var onMessageReceived: ((ChatMessage) -> Unit)? = null
    private var onUserTyping: ((chatId: Long, userId: Long, userName: String) -> Unit)? = null
    private var onUserStoppedTyping: ((chatId: Long, userId: Long) -> Unit)? = null
    private var onMessageRead: ((messageId: Long, userId: Long, readAt: String) -> Unit)? = null
    private var onUserOnline: ((userId: Long) -> Unit)? = null
    private var onUserOffline: ((userId: Long, lastSeenAt: String?) -> Unit)? = null
    private var onGroupCreated: ((chatId: Long, chatName: String, chatImageUrl: String?, createdBy: Long, createdAt: String) -> Unit)? = null
    private var onAddedToGroup: ((chatId: Long, chatName: String) -> Unit)? = null
    private var onParticipantLeft: ((chatId: Long, userId: Long) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null
    private var onConnectedCallback: (() -> Unit)? = null

    private var onPrivateChatCreated: ((chatId: Long, createdBy: Long, createdByName: String, createdByImage: String?, createdAt: String) -> Unit)? = null

    fun connect(
        deviceType: String = "Android",
        deviceId: String,
        onConnected: () -> Unit
    ) {
        // ✅ Ako je već connected, ne pokušavaj ponovo
        if (isConnected()) {
            Log.d("ChatManager", "⚠️ Already connected, skipping...")
            onConnected()
            return
        }

        // ✅ Ako se već reconnectuje, sačekaj
        if (isReconnecting) {
            Log.d("ChatManager", "⚠️ Already reconnecting, skipping...")
            return
        }

        // ✅ Sačuvaj parametre za reconnect
        this.deviceType = deviceType
        this.deviceId = deviceId
        this.onConnectedCallback = onConnected

        Log.d("ChatManager", "🔌 Connecting to SignalR...")

        hubConnection = HubConnectionBuilder.create("$baseUrl" + "chatHub")
            .withAccessTokenProvider(Single.defer {
                Single.just(authTokenProvider())
            })
            .withHeader("DeviceType", deviceType)
            .withHeader("DeviceId", deviceId)
            .build()

        setupEventHandlers()
        setupConnectionHandlers() // ✅ NOVO

        // Start connection
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.start()?.blockingAwait()
                withContext(Dispatchers.Main) {
                    Log.d("ChatManager", "✅ Connected to SignalR")
                    onConnectedCallback?.invoke()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("ChatManager", "❌ Connection failed: ${e.message}", e)
                    onError?.invoke(e.message ?: "Connection failed")

                    // ✅ Pokušaj reconnect nakon 3 sekunde
                    if (shouldAutoReconnect) {
                        scheduleReconnect()
                    }
                }
            }
        }
    }

    private fun setupConnectionHandlers() {
        // ✅ Handler kada se veza prekine
        hubConnection?.onClosed { error ->
            Log.w("ChatManager", "🔌 Connection closed: ${error?.message}")

            CoroutineScope(Dispatchers.Main).launch {
                // Pokušaj reconnect ako nije намерно diskonektovan
                if (shouldAutoReconnect && !isReconnecting) {
                    scheduleReconnect()
                }
            }
        }
    }

    private fun scheduleReconnect() {
        if (isReconnecting) {
            Log.d("ChatManager", "⚠️ Already reconnecting...")
            return
        }

        isReconnecting = true
        Log.d("ChatManager", "🔄 Scheduling reconnect in 3 seconds...")

        CoroutineScope(Dispatchers.IO).launch {
            kotlinx.coroutines.delay(3000) // Čekaj 3 sekunde

            if (shouldAutoReconnect && !isConnected()) {
                Log.d("ChatManager", "🔄 Attempting to reconnect...")
                attemptReconnect()
            } else {
                isReconnecting = false
            }
        }
    }

    private fun attemptReconnect(maxAttempts: Int = 5) {
        CoroutineScope(Dispatchers.IO).launch {
            var attempts = 0

            while (attempts < maxAttempts && shouldAutoReconnect && !isConnected()) {
                attempts++
                Log.d("ChatManager", "🔄 Reconnect attempt $attempts/$maxAttempts")

                try {
                    // Zatvori staru konekciju ako postoji
                    try {
                        hubConnection?.stop()?.blockingAwait()
                    } catch (e: Exception) {
                        // Ignoriši greške pri zatvaranju
                    }

                    // Kreiraj novu konekciju
                    hubConnection = HubConnectionBuilder.create("$baseUrl" + "chatHub")
                        .withAccessTokenProvider(Single.defer {
                            Single.just(authTokenProvider())
                        })
                        .withHeader("DeviceType", deviceType)
                        .withHeader("DeviceId", deviceId)
                        .build()

                    setupEventHandlers()
                    setupConnectionHandlers()

                    // Pokušaj da se konektuješ
                    hubConnection?.start()?.blockingAwait()

                    withContext(Dispatchers.Main) {
                        Log.d("ChatManager", "✅ Reconnected successfully!")
                        isReconnecting = false
                        onConnectedCallback?.invoke()
                    }

                    return@launch // Uspešan reconnect

                } catch (e: Exception) {
                    Log.e("ChatManager", "❌ Reconnect attempt $attempts failed: ${e.message}")

                    if (attempts < maxAttempts) {
                        // Eksponencijalno backoff: 3s, 6s, 12s, 24s, 48s
                        val delayMs = (3000 * Math.pow(2.0, (attempts - 1).toDouble())).toLong()
                        Log.d("ChatManager", "⏳ Waiting ${delayMs}ms before next attempt...")
                        kotlinx.coroutines.delay(delayMs)
                    }
                }
            }

            // Ako svi pokušaji ne uspeju
            withContext(Dispatchers.Main) {
                isReconnecting = false
                Log.e("ChatManager", "❌ Failed to reconnect after $maxAttempts attempts")
                onError?.invoke("Failed to reconnect to chat server")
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
                val chatId = (data["chatId"] as Double).toLong()
                val userId = (data["userId"] as Double).toLong()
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
                val chatId = (data["chatId"] as Double).toLong()
                val userId = (data["userId"] as Double).toLong()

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
                val messageId = (data["messageId"] as Double).toLong()
                val userId = (data["userId"] as Double).toLong()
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
                val userId = (data["userId"] as Double).toLong()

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
                val userId = (data["userId"] as Double).toLong()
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
                val chatId = (data["chatId"] as Double).toLong()
                val chatName = data["chatName"] as String
                val chatImageUrl = data["chatImageUrl"] as? String
                val createdBy = (data["createdBy"] as Double).toLong()
                val createdAt = data["createdAt"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onGroupCreated?.invoke(chatId, chatName, chatImageUrl, createdBy, createdAt)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing group created event", e)
            }
        }, String::class.java)

        // ===== NEW: Private chat created =====
        hubConnection?.on("PrivateChatCreated", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toLong()
                val createdBy = (data["createdBy"] as Double).toLong()
                val createdByName = data["createdByName"] as String
                val createdByImage = data["createdByImage"] as? String
                val createdAt = data["createdAt"] as String

                CoroutineScope(Dispatchers.Main).launch {
                    onPrivateChatCreated?.invoke(chatId, createdBy, createdByName, createdByImage, createdAt)
                }
            } catch (e: Exception) {
                Log.e("ChatManager", "Error parsing private chat created event", e)
            }
        }, String::class.java)

        // Added to group
        hubConnection?.on("AddedToGroup", { dataJson: String ->
            try {
                val data = gson.fromJson<Map<String, Any>>(dataJson,
                    object : TypeToken<Map<String, Any>>() {}.type)
                val chatId = (data["chatId"] as Double).toLong()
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
                val chatId = (data["chatId"] as Double).toLong()
                val userId = (data["userId"] as Double).toLong()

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

    fun sendPrivateMessage(recipientUserId: Long, messageContent: String) {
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

    fun sendGroupMessage(chatId: Long, messageContent: String) {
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

    fun createGroupChat(groupName: String, participantUserIds: List<Long>) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ids = participantUserIds.map { it }
                hubConnection?.send("CreateGroupChat", groupName, ids)
                Log.d("ChatManager", "Group chat created: $groupName")
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to create group", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Failed to create group: ${e.message}")
                }
            }
        }
    }

    fun notifyTyping(chatId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("UserTyping", chatId)
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send typing notification", e)
            }
        }
    }

    fun notifyStoppedTyping(chatId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.send("UserStoppedTyping", chatId)
            } catch (e: Exception) {
                Log.e("ChatManager", "Failed to send stopped typing notification", e)
            }
        }
    }

    fun markMessageAsRead(messageId: Long) {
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

    fun setOnUserTyping(callback: (chatId: Long, userId: Long, userName: String) -> Unit) {
        onUserTyping = callback
    }

    fun setOnUserStoppedTyping(callback: (chatId: Long, userId: Long) -> Unit) {
        onUserStoppedTyping = callback
    }

    fun setOnMessageRead(callback: (messageId: Long, userId: Long, readAt: String) -> Unit) {
        onMessageRead = callback
    }

    fun setOnUserOnline(callback: (userId: Long) -> Unit) {
        onUserOnline = callback
    }

    fun setOnUserOffline(callback: (userId: Long, lastSeenAt: String?) -> Unit) {
        onUserOffline = callback
    }

    fun setOnGroupCreated(callback: (chatId: Long, chatName: String, chatImageUrl: String?, createdBy: Long, createdAt: String) -> Unit) {
        onGroupCreated = callback
    }

    // ===== NEW: Private chat created callback =====
    fun setOnPrivateChatCreated(callback: (chatId: Long, createdBy: Long, createdByName: String, createdByImage: String?, createdAt: String) -> Unit) {
        onPrivateChatCreated = callback
    }

    fun setOnAddedToGroup(callback: (chatId: Long, chatName: String) -> Unit) {
        onAddedToGroup = callback
    }

    fun setOnParticipantLeft(callback: (chatId: Long, userId: Long) -> Unit) {
        onParticipantLeft = callback
    }

    fun setOnError(callback: (String) -> Unit) {
        onError = callback
    }

    fun disconnect() {
        shouldAutoReconnect = false // ✅ Spreči auto-reconnect

        CoroutineScope(Dispatchers.IO).launch {
            try {
                hubConnection?.stop()?.blockingAwait()
                Log.d("ChatManager", "🔌 Disconnected from SignalR")
            } catch (e: Exception) {
                Log.e("ChatManager", "❌ Error during disconnect: ${e.message}", e)
            } finally {
                isReconnecting = false
            }
        }
    }

    // ✅ DODAJ funkciju za ručni reconnect:
    fun reconnect() {
        shouldAutoReconnect = true
        if (!isConnected() && !isReconnecting) {
            scheduleReconnect()
        }
    }

    fun isConnected(): Boolean {
        return hubConnection?.connectionState == HubConnectionState.CONNECTED
    }

    fun getConnectionState(): HubConnectionState? {
        return hubConnection?.connectionState
    }
}