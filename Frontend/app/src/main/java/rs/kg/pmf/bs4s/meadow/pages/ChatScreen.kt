package rs.kg.pmf.bs4s.meadow.pages

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Services.ParticipantResponse
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.manager.ChatManager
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

    var blockedUserIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var blockedUsersLoaded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val repository = remember { ChatRepository(RetrofitClient.chatService) }

    // Prati IME (keyboard) visibility
    val imeInsets = WindowInsets.ime
    val density = LocalDensity.current
    val imeHeight = with(density) { imeInsets.getBottom(density).toDp() }

    var showMembersSheet by remember { mutableStateOf(false) }
    var chatMembers by remember { mutableStateOf<List<ParticipantResponse>>(emptyList()) }
    var membersLoading by remember { mutableStateOf(false) }

    fun loadChatMembers() {
        membersLoading = true
        coroutineScope.launch {
            try {
                val result = repository.getChatDetails(chatId)
                result.onSuccess { details ->
                    chatMembers = details.participants
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                membersLoading = false
            }
        }
    }

    // Auto-scroll kada se tastatura otvori
    LaunchedEffect(imeHeight) {
        if (imeHeight > 0.dp && messages.isNotEmpty()) {
            delay(100) // Čekaj da se layout ažurira
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(chatId) {
        // Očisti sve pre nego što počneš
        messages = emptyList()
        isLoading = true
        errorMessage = null
        blockedUsersLoaded = false

        // Prvo učitaj blokirane korisnike
        try {
            val securityService = RetrofitClient.securityService
            val response = securityService.getBlockedUsers()
            if (response.isSuccessful) {
                val blocked = response.body()?.blockedUsers?.map { it.userId }?.toSet() ?: emptySet()
                blockedUserIds = blocked
            }
        } catch (e: Exception) {
            Log.d(null, e.message ?: "Greška")
        } finally {
            blockedUsersLoaded = true
        }

        // Zatim učitaj poruke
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

            if (messages.isNotEmpty()) {
                listState.scrollToItem(messages.size - 1)
            }

            messages.filter { !it.isSentByMe && !it.isRead }.forEach { message ->
                chatManager.markMessageAsRead(message.messageId)
            }

            // ✅ Postavi isLoading na false TEK OVDE
            isLoading = false
        }.onFailure { error ->
            errorMessage = error.message ?: "Neuspešno učitavanje poruka"
            isLoading = false
        }
    }

    LaunchedEffect(chatManager) {
        chatManager.setOnMessageReceived { message ->
            // Ne dodavaj poruke dok se blokirani korisnici ne učitaju
            if (!blockedUsersLoaded) return@setOnMessageReceived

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

                if (message.senderId != currentUserId) {
                    chatManager.markMessageAsRead(message.messageId)
                }

                coroutineScope.launch {
                    delay(100)
                    listState.animateScrollToItem(messages.size - 1)
                }
            }
        }

        chatManager.setOnUserTyping { typingChatId, userId, userName ->
            if (typingChatId == chatId && userId != currentUserId) {
                // ✅ Filter out blocked users from typing indicator
                if (userId !in blockedUserIds) {
                    typingUsers = typingUsers + (userId to userName)

                    // ✅ Auto-clear typing after 3 seconds if stop signal not received
                    coroutineScope.launch {
                        delay(3000)
                        typingUsers = typingUsers - userId
                    }
                }
            }
        }

        chatManager.setOnUserStoppedTyping { typingChatId, userId ->
            if (typingChatId == chatId) {
                typingUsers = typingUsers - userId
            }
        }

        chatManager.setOnMessageRead { messageId, userId, readAt ->
            messages = messages.map { msg ->
                if (msg.messageId == messageId) msg.copy(isRead = true) else msg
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
                delay(2000) // Wait 2 seconds of inactivity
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

    DisposableEffect(Unit) {
        onDispose {
            typingJob?.cancel()
            if (isTyping) {
                chatManager.notifyStoppedTyping(chatId)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                AsyncImage(
                                    model = if (chatImage?.startsWith("http") == true) {
                                        chatImage
                                    } else {
                                        BASE_IMAGE_URL + chatImage
                                    },
                                    contentDescription = "Chat Avatar",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (chatType == "Private") {
                                                navController.navigate(Routes.profile(recipientUserId))
                                            }
                                        },
                                    contentScale = ContentScale.Crop,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(
                                    modifier = Modifier.weight(1f, fill = false),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        text = chatName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable {
                                            if (chatType == "Private") {
                                                navController.navigate(Routes.profile(recipientUserId))
                                            }
                                        },
                                    )

                                    if (typingUsers.isNotEmpty()) {
                                        val typingText = when {
                                            typingUsers.size == 1 -> "${typingUsers.values.first()} piše..."
                                            typingUsers.size == 2 -> "${
                                                typingUsers.values.joinToString(
                                                    " i "
                                                )
                                            } pišu..."

                                            else -> "${
                                                typingUsers.values.take(2).joinToString(", ")
                                            } i još ${typingUsers.size - 2} pišu..."
                                        }

                                        Text(
                                            text = typingText,
                                            fontSize = 12.sp,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (chatType == "Group") {
                                IconButton(
                                    onClick = {
                                        showMembersSheet = true
                                        loadChatMembers()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = "Members",
                                        tint = Color.White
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
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
            ) {
                // Messages Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        errorMessage != null -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = errorMessage ?: "Nepoznata greška", color = Color.Red)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = {
                                    coroutineScope.launch {
                                        isLoading = true
                                        errorMessage = null

                                        // Prvo učitaj blokirane
                                        try {
                                            val securityService = RetrofitClient.securityService
                                            val response = securityService.getBlockedUsers()
                                            if (response.isSuccessful) {
                                                val blocked = response.body()?.blockedUsers?.map { it.userId }?.toSet() ?: emptySet()
                                                blockedUserIds = blocked
                                            }
                                        } catch (e: Exception) {
                                            Log.d(null, e.message ?: "Greška")
                                        } finally {
                                            blockedUsersLoaded = true
                                        }

                                        // Zatim poruke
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
                        messages.isEmpty() && !isLoading -> {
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
                                contentPadding = PaddingValues(
                                    start = 8.dp,
                                    end = 8.dp,
                                    top = 8.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                items(messages) { message ->
                                    MessageBubble(
                                        message = message,
                                        navController = navController,
                                        isBlocked = message.senderId in blockedUserIds
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }

                // Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        placeholder = { Text("Ukucaj poruku...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF5F5F5),
                            unfocusedContainerColor = Color(0xFFF5F5F5),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                val sentMessage = messageText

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

                                // Scroll na dno nakon slanja
                                coroutineScope.launch {
                                    delay(50)
                                    if (messages.isNotEmpty()) {
                                        listState.animateScrollToItem(messages.size - 1)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(end = 8.dp)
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

            if (showMembersSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showMembersSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    ChatMembersContent(
                        chatName = chatName,
                        members = chatMembers,
                        isLoading = membersLoading,
                        blockedUserIds = blockedUserIds,
                        onMemberClick = { member ->
                            showMembersSheet = false
                            navController.navigate(Routes.profile(member.userId))
                        },
                        onDismiss = { showMembersSheet = false }
                    )
                }
            }
        }

        // Loading overlay preko celog ekrana
        if (isLoading || !blockedUsersLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(50.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Učitavanje poruka...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: MessageItem,
    navController: NavController,
    isBlocked: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isSentByMe) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isSentByMe) {
            AsyncImage(
                model = if (message.senderImage?.startsWith("http") == true) {
                    message.senderImage
                } else {
                    BASE_IMAGE_URL + message.senderImage
                },
                contentDescription = "Sender Avatar",
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable {
                        navController.navigate(Routes.profile(message.senderId))
                    },
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (message.isSentByMe) Alignment.End else Alignment.Start
        ) {
            if (!message.isSentByMe) {
                val txt = if (isBlocked) {
                    "Blokiran korisnik"
                } else {
                    message.senderName
                }
                Text(
                    text = txt,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isBlocked) Color.Gray else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 12.dp, bottom = 2.dp)
                        .clickable {
                            if (!isBlocked) {
                                navController.navigate(Routes.profile(message.senderId))
                            }
                        }
                )
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = if (message.isSentByMe) 16.dp else 4.dp,
                    topEnd = if (message.isSentByMe) 4.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = when {
                    isBlocked -> Color(0xFFEEEEEE) // ✅ Gray for blocked
                    message.isSentByMe -> Color(0xFFDCF8C6)
                    else -> Color.White
                },
                shadowElevation = if (isBlocked) 0.dp else 1.dp
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    val txt = if (isBlocked) {
                        "***************"
                    } else {
                        message.content
                    }
                    Text(
                        text = txt,
                        fontSize = 15.sp,
                        color = if (isBlocked) Color.Gray else Color.Black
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

// ================================================
// MEMBERS BOTTOM SHEET CONTENT
// ================================================
@Composable
fun ChatMembersContent(
    chatName: String,
    members: List<ParticipantResponse>,
    isLoading: Boolean,
    blockedUserIds: Set<Long>,
    onMemberClick: (ParticipantResponse) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = chatName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${members.size} članova",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }

        Divider()

        // Members List
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(members) { member ->
                    MemberListItem(
                        member = member,
                        isBlocked = member.userId in blockedUserIds,
                        onClick = { onMemberClick(member) }
                    )
                    Divider()
                }
            }
        }
    }
}

// ================================================
// MEMBER LIST ITEM
// ================================================
@Composable
fun MemberListItem(
    member: ParticipantResponse,
    isBlocked: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Member Avatar
        Box {
            AsyncImage(
                model = if (member.picture?.startsWith("http") == true) {
                    member.picture
                } else {
                    BASE_IMAGE_URL + member.picture
                },
                contentDescription = if (isBlocked) "Blokiran korisnik" else "${member.firstName} ${member.lastName}",
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            // Online indicator
            if (member.isOnline && !isBlocked) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Member Info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBlocked) "Blokiran korisnik" else "${member.firstName} ${member.lastName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isBlocked) Color.Gray else Color.Unspecified
                )

                if (member.isAdmin && !isBlocked) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Admin",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!isBlocked) {
                Text(
                    text = if (member.isOnline) "Online" else "Offline",
                    fontSize = 13.sp,
                    color = if (member.isOnline) Color(0xFF4CAF50) else Color.Gray
                )
            }
        }
    }
}