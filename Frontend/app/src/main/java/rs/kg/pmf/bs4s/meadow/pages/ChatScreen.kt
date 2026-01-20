package rs.kg.pmf.bs4s.meadow.pages

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.manager.ChatManager
import rs.kg.pmf.bs4s.meadow.manager.ChatMessage
import rs.kg.pmf.bs4s.meadow.repository.ChatRepository
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

data class MessageItem(
    val messageId: Long,
    val chatId: Long,
    val senderId: Long,
    val senderName: String,
    val senderImage: String?,
    val content: String,
    val sentAt: String,
    val messageType: String,
    val isRead: Boolean = false,
    val isSentByMe: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    navController: NavController,
    chatId: Long,
    chatName: String,
    chatType: String,
    recipientUserId: Long,
    chatManager: ChatManager,
    currentUserId: Long,
    chatImage: String
) {
    var messages by remember { mutableStateOf<List<MessageItem>>(emptyList()) }
    var messageText by remember { mutableStateOf("") }
    var isTyping by remember { mutableStateOf(false) }
    var typingUsers by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Create repository
    val repository = remember {
        ChatRepository(RetrofitClient.chatService)
    }

    // Load messages from API
    LaunchedEffect(chatId) {
        isLoading = true
        errorMessage = null

        val result = repository.getChatMessages(chatId)
        result.onSuccess { response ->
            // Convert API response to MessageItem
            messages = response.messages.map { msg ->
                MessageItem(
                    messageId = msg.messageId,
                    chatId = msg.chatId,
                    senderId = msg.senderId,
                    senderName = msg.senderName,
                    senderImage = msg.senderImage,
                    content = msg.content,
                    sentAt = msg.sentAt,
                    messageType = msg.messageType,
                    isRead = msg.isRead,
                    isSentByMe = msg.isSentByMe
                )
            }
            isLoading = false

            // Scroll to bottom after loading
            if (messages.isNotEmpty()) {
                listState.scrollToItem(messages.size - 1)
            }

            messages.filter { !it.isSentByMe && !it.isRead }.forEach { message ->
                chatManager.markMessageAsRead(message.messageId)
            }

        }.onFailure { error ->
            errorMessage = error.message ?: "Neuspešno učitavanje poruka"
            isLoading = false
        }
    }

    // Setup SignalR listeners
    LaunchedEffect(chatManager) {
        // Message received
        chatManager.setOnMessageReceived { message ->
            if (message.chatId == chatId) {
                val newMessage = MessageItem(
                    messageId = message.messageId,
                    chatId = message.chatId,
                    senderId = message.senderId,
                    senderName = message.senderName,
                    senderImage = message.senderImage,
                    content = message.content,
                    sentAt = message.sentAt,
                    messageType = message.messageType,
                    isSentByMe = message.senderId == currentUserId
                )
                messages = messages + newMessage

                // Mark as read if not sent by me
                if (message.senderId != currentUserId) {
                    chatManager.markMessageAsRead(message.messageId)
                }

                // Scroll to bottom
                coroutineScope.launch {
                    delay(100) // Small delay to ensure message is rendered
                    listState.animateScrollToItem(messages.size - 1)
                }
            }
        }

        // Typing indicators
        chatManager.setOnUserTyping { typingChatId, userId, userName ->
            if (typingChatId == chatId && userId != currentUserId) {
                typingUsers = typingUsers + (userId to userName)
            }
        }

        chatManager.setOnUserStoppedTyping { typingChatId, userId ->
            if (typingChatId == chatId) {
                typingUsers = typingUsers - userId
            }
        }

        // Read receipts
        chatManager.setOnMessageRead { messageId, userId, readAt ->
            messages = messages.map { msg ->
                if (msg.messageId == messageId) {
                    msg.copy(isRead = true)
                } else msg
            }
        }
    }

    var typingJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(messageText) {
        if (messageText.isNotEmpty()) {
            if (!isTyping) {
                isTyping = true
                chatManager.notifyTyping(chatId)
            }

            typingJob?.cancel()

            typingJob = coroutineScope.launch {
                delay(2000)
                if (isTyping) {
                    isTyping = false
                    chatManager.notifyStoppedTyping(chatId)
                }
            }
        } else {
            typingJob?.cancel()
            if (isTyping) {
                isTyping = false
                chatManager.notifyStoppedTyping(chatId)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = BASE_IMAGE_URL + chatImage,
                            contentDescription = "Chat Avatar",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    navController.navigate("${Routes.Profil}/$recipientUserId")
                                },
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = chatName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (typingUsers.isNotEmpty()) {
                                Text(
                                    text = "${typingUsers.values.first()} piše...",
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Messages list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    errorMessage != null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = errorMessage ?: "Nepoznata greška",
                                color = Color.Red
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = {
                                coroutineScope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    val result = repository.getChatMessages(chatId)
                                    result.onSuccess { response ->
                                        messages = response.messages.map { msg ->
                                            MessageItem(
                                                messageId = msg.messageId,
                                                chatId = msg.chatId,
                                                senderId = msg.senderId,
                                                senderName = msg.senderName,
                                                senderImage = msg.senderImage,
                                                content = msg.content,
                                                sentAt = msg.sentAt,
                                                messageType = msg.messageType,
                                                isRead = msg.isRead,
                                                isSentByMe = msg.isSentByMe
                                            )
                                        }
                                        isLoading = false
                                    }.onFailure { error ->
                                        errorMessage = error.message
                                        isLoading = false
                                    }
                                }
                            }) {
                                Text("Pokušaj ponovo")
                            }
                        }
                    }
                    messages.isEmpty() -> {
                        Text(
                            text = "Nema poruka\nPošalji poruku prvi!",
                            modifier = Modifier.align(Alignment.Center),
                            color = Color.Gray
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            items(messages) { message ->
                                MessageBubble(message = message)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // Input area
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ukucaj poruku...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF5F5F5),
                            unfocusedContainerColor = Color(0xFFF5F5F5),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                val sentMessage = messageText

                                // Send via SignalR
                                if (chatType == "Private") {
                                    chatManager.sendPrivateMessage(recipientUserId, sentMessage)
                                } else {
                                    chatManager.sendGroupMessage(chatId, sentMessage)
                                }

                                messageText = ""

                                if (isTyping) {
                                    chatManager.notifyStoppedTyping(chatId)
                                    isTyping = false
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: MessageItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isSentByMe) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isSentByMe) {
            // Sender avatar
            AsyncImage(
                model = message.senderImage ?: "https://via.placeholder.com/150",
                contentDescription = "Sender Avatar",
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (message.isSentByMe) Alignment.End else Alignment.Start
        ) {
            if (!message.isSentByMe) {
                Text(
                    text = message.senderName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 2.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = if (message.isSentByMe) 16.dp else 4.dp,
                    topEnd = if (message.isSentByMe) 4.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = if (message.isSentByMe) Color(0xFFDCF8C6) else Color.White,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = message.content,
                        fontSize = 15.sp,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatMessageTime(message.sentAt),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )

                        if (message.isSentByMe) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (message.isRead) "✓✓" else "✓",
                                fontSize = 12.sp,
                                color = if (message.isRead)
                                    MaterialTheme.colorScheme.primary
                                else
                                    Color.Gray
                            )
                        }
                    }
                }
            }
        }

        if (message.isSentByMe) {
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

private fun formatMessageTime(timestamp: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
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