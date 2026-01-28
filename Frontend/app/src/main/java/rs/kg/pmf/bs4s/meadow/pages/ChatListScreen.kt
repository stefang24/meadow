package rs.kg.pmf.bs4s.meadow.pages

import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Services.ChatItemResponse
import rs.kg.pmf.bs4s.meadow.manager.ChatManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.repository.ChatRepository
import java.text.SimpleDateFormat
import java.util.*

data class ChatItem(
    val chatId: Long,
    val chatType: String,
    val name: String,
    val imageUrl: String?,
    val lastMessage: String?,
    val lastMessageTime: String?,
    val unreadCount: Int = 0,
    val isOnline: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    navController: NavController,
    chatManager: ChatManager
) {
    var chats by remember { mutableStateOf<List<ChatItemResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var blockedUserIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val repository = remember {
        ChatRepository(RetrofitClient.chatService)
    }

    DisposableEffect(lifecycleOwner) {
        Log.d("ChatListScreen", "USO")
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isLoading = true

                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    // Prvo učitaj blokirane korisnike
                    try {
                        val securityService = RetrofitClient.securityService
                        val response = securityService.getBlockedUsers()
                        if (response.isSuccessful) {
                            val blocked = response.body()?.blockedUsers?.map { it.userId }?.toSet() ?: emptySet()
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                blockedUserIds = blocked
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("ChatListScreen", "Error loading blocked users", e)
                    }

                    // Zatim učitaj chatove
                    val result = repository.getUserChats()
                    result.onSuccess { fetchedChats ->
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            chats = fetchedChats
                            isLoading = false // Postavi na false tek kada se chats učitaju
                        }
                    }.onFailure { error ->
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            errorMessage = error.message
                            isLoading = false // Postavi na false i u slučaju greške
                        }
                    }
                }

                if (!chatManager.isConnected()) {
                    val deviceId = Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.ANDROID_ID
                    )

                    Log.d("ChatListScreen", "🔌 Reconnecting ChatManager...")
                    chatManager.connect(
                        deviceType = "Android",
                        deviceId = deviceId
                    ) {
                        Log.d("ChatListScreen", "✅ ChatManager reconnected")
                    }
                }

                chatManager.setOnMessageReceived { message ->
                    chats = chats.map { chat ->
                        if (chat.chatId == message.chatId) {
                            val isLastMessageBlocked = message.senderId?.let { it in blockedUserIds } ?: false
                            chat.copy(
                                lastMessage = if (isLastMessageBlocked) {
                                    "***************"
                                } else {
                                    message.content
                                },
                                lastMessageTime = message.sentAt,
                                unreadCount = chat.unreadCount + 1
                            )
                        } else {
                            chat
                        }
                    }.sortedByDescending { it.lastMessageTime }
                }

                chatManager.setOnMessageRead { messageId, userId, readAt ->
                    chats = chats.map { chat ->
                        if (chat.unreadCount > 0) {
                            chat.copy(unreadCount = maxOf(0, chat.unreadCount - 1))
                        } else {
                            chat
                        }
                    }
                }

                chatManager.setOnUserOnline { userId ->
                    chats = chats.map { chat ->
                        if (chat.chatType == "Private" && chat.recipientUserId == userId) {
                            chat.copy(isOnline = true)
                        } else {
                            chat
                        }
                    }
                }

                chatManager.setOnUserOffline { userId, lastSeenAt ->
                    chats = chats.map { chat ->
                        if (chat.chatType == "Private" && chat.recipientUserId == userId) {
                            chat.copy(isOnline = false)
                        } else {
                            chat
                        }
                    }
                }


                // Listen for new private chats
                chatManager.setOnPrivateChatCreated { chatId, createdBy, createdByName, createdByImage, createdAt ->
                    // Refresh chat list to show new chat
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        val result = repository.getUserChats()
                        result.onSuccess { fetchedChats ->
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                chats = fetchedChats
                            }
                        }
                    }
                }

                // Listen for new group chats
                chatManager.setOnGroupCreated { chatId, chatName, chatImageUrl, createdBy, createdAt ->
                    // Refresh chat list to show new group
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        val result = repository.getUserChats()
                        result.onSuccess { fetchedChats ->
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                chats = fetchedChats
                            }
                        }
                    }
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Četovi") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                errorMessage != null -> {
                    Text(
                        text = "Greška: $errorMessage",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.Red
                    )
                }
                chats.isEmpty() -> {
                    EmptyChatsView(modifier = Modifier.align(Alignment.Center))
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(chats) { chat ->
                            ChatListItem(
                                chat = chat,
                                blockedUserIds = blockedUserIds,
                                onClick = {
                                    chats = chats.map {
                                        if (it.chatId == chat.chatId) {
                                            it.copy(unreadCount = 0)
                                        } else {
                                            it
                                        }
                                    }
                                    navController.navigate("chat/${chat.chatId}?chatName=${chat.chatName ?: "Chat"}&chatType=${chat.chatType}&recipientUserId=${chat.recipientUserId}&chatImage=${chat.chatImageUrl}")
                                }
                            )
                            Divider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatListItem(
    chat: ChatItemResponse,
    blockedUserIds: Set<Long>,
    onClick: () -> Unit
) {
    // Proveri da li je pošiljaoc poslednje poruke blokiran
    val isLastMessageBlocked = chat.lastMessageSenderId?.let { it in blockedUserIds } ?: false

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar with online indicator
        Box {
            AsyncImage(
                model = if (chat.chatImageUrl?.startsWith("http") == true) {
                    chat.chatImageUrl
                } else {
                    BASE_IMAGE_URL + chat.chatImageUrl
                },
                contentDescription = "Chat Avatar",
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            if (chat.isOnline && chat.chatType == "Private") {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                        .padding(2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Chat info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = chat.chatName!!,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = formatTime(chat.lastMessageTime),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLastMessageBlocked) {
                        "***************"
                    } else {
                        chat.lastMessage ?: "Nema poruka"
                    },
                    fontSize = 14.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (chat.unreadCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyChatsView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nema četova",
            fontSize = 18.sp,
            color = Color.Gray
        )
    }
}

private fun formatTime(timestamp: String?): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val date = sdf.parse(timestamp) ?: return ""

        val now = Calendar.getInstance()
        val messageTime = Calendar.getInstance().apply { time = date }

        when {
            now.get(Calendar.DAY_OF_YEAR) == messageTime.get(Calendar.DAY_OF_YEAR) &&
                    now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) -> {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            }
            now.get(Calendar.DAY_OF_YEAR) - 1 == messageTime.get(Calendar.DAY_OF_YEAR) &&
                    now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) -> {
                "Juče " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            }
            else -> {
                SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(date)
            }
        }
    } catch (e: Exception) {
        ""
    }
}