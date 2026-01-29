package rs.kg.pmf.bs4s.meadow.pages

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Views.MeetingDetailsViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingDetailsViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.InvitationsViewModel
import rs.kg.pmf.bs4s.meadow.Views.InvitationsViewModelFactory
import rs.kg.pmf.bs4s.meadow.models.MeetingInvitationDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private fun getImageUrl(picture: String?): String? {
    if (picture.isNullOrBlank()) return null
    return if (picture.startsWith("http://") || picture.startsWith("https://")) {
        picture
    } else {
        "$BASE_IMAGE_URL$picture"
    }
}

private fun isPastMeeting(meetingDate: String, startTime: String): Boolean {
    return try {
        val date = java.time.LocalDate.parse(meetingDate.take(10))
        val time = java.time.LocalTime.parse(startTime.take(5))
        val meetingDateTime = java.time.LocalDateTime.of(date, time)
        meetingDateTime.isBefore(java.time.LocalDateTime.now())
    } catch (e: Exception) {
        false
    }
}

// NEW CODE:
private fun formatJoinedDate(joinedAt: String): String {
    return try {
        // Parse the UTC datetime
        val utcDateTime = java.time.LocalDateTime.parse(joinedAt.take(19))

        // Convert to local time (assuming server returns UTC)
        val localDateTime = utcDateTime.atZone(java.time.ZoneId.of("UTC"))
            .withZoneSameInstant(java.time.ZoneId.systemDefault())
            .toLocalDateTime()

        val now = java.time.LocalDateTime.now()
        val minutesAgo = java.time.Duration.between(localDateTime, now).toMinutes()

        when {
            minutesAgo < 1 -> "upravo"
            minutesAgo < 60 -> "pre $minutesAgo min"
            minutesAgo < 1440 -> "pre ${minutesAgo / 60}h"
            else -> localDateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        }
    } catch (e: Exception) {
        ""
    }
}

// ============================================================================
// MEETING DETAILS SCREEN
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeetingDetailsScreen(
    viewModelFactory: MeetingDetailsViewModelFactory,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onChatClick: (Long) -> Unit,
    onUserClick: (Long) -> Unit = {}
) {
    val viewModel: MeetingDetailsViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState
    val meeting = uiState.meeting
    val uriHandler = LocalUriHandler.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    val canJoin = meeting?.meetingVisibility == "Public"
    var showKickDialog by remember { mutableStateOf(false) }
    var userToKick by remember { mutableStateOf<Long?>(null) }

    // ✅ ADDED: Reload meeting details when screen becomes visible
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                // Reload data when returning from edit screen
                viewModel.reloadMeetingDetails()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }

    // Clear messages after showing
    LaunchedEffect(uiState.actionSuccess, uiState.error) {
        if (uiState.actionSuccess != null || uiState.error != null) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearMessages()
        }
    }

    // ✅ ADDED: Handle deleted meeting - navigate back
    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) {
            onBackClick()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalji sastanka", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Nazad")
                    }
                },
                actions = {
                    if (meeting?.isCreator == true) {
                        IconButton(onClick = onEditClick) {
                            Icon(Icons.Default.Edit, "Izmeni")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, "Obriši", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OffWhite
                )
            )
        },
        containerColor = OffWhite
    ) { paddingValues ->

        when {
            uiState.isLoading && meeting == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PurplePrimary)
                }
            }

            // ✅ ADDED: Show error if meeting not found
            uiState.error != null && meeting == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            "Sastanak nije pronađen",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "Ovaj sastanak je možda obrisan",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                        Button(
                            onClick = onBackClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PurplePrimary
                            )
                        ) {
                            Text("Nazad")
                        }
                    }
                }
            }

            meeting != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // Title Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Black, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                meeting.title,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Black
                            )
                        }
                    }

                    // Meeting Type Indicator
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Black, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (meeting.meetingFormat == 0) Icons.Default.Person else Icons.Default.Group,
                                    contentDescription = null,
                                    tint = PurplePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        "Tip sastanka",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        if (meeting.meetingFormat == 0) "1-na-1" else "Grupni",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                color = if (meeting.meetingVisibility == "Public")
                                    PurplePrimary.copy(alpha = 0.1f)
                                else
                                    Color(0xFFFFF3CD),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    if (meeting.meetingVisibility == "Public") "Javni" else "Privatni",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (meeting.meetingVisibility == "Public") PurplePrimary else Color(0xFF856404)
                                )
                            }
                        }
                    }

                    // Creator Info
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Black, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // ✅ FIXED: Added ContentScale.Crop to fill the image properly
                            AsyncImage(
                                model = getImageUrl(meeting.creatorPicture),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SoftPurple)
                            )
                            Column {
                                Text("Kreirao/la", fontSize = 12.sp, color = Color.Gray)
                                Text(
                                    meeting.creatorName ?: "Nepoznato",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Meeting Details
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Black, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DetailRow(
                                icon = Icons.Default.DateRange,
                                label = "Datum",
                                value = formatDisplayDate(meeting.meetingDate)
                            )
                            DetailRow(
                                icon = Icons.Default.Schedule,
                                label = "Vreme",
                                value = "${formatTime(meeting.startTime)} - ${formatTime(meeting.endTime)}"
                            )
                            DetailRow(
                                icon = Icons.Default.Group,
                                label = "Učesnici",
                                value = "${meeting.currentParticipantsCount}/${meeting.participantsCount}"
                            )

                            if (meeting.isOnline && !meeting.onlineMeetingLink.isNullOrBlank()) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Videocam,
                                            null,
                                            tint = PurplePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text("Online sastanak", fontWeight = FontWeight.Medium)
                                    }
                                    TextButton(
                                        onClick = { uriHandler.openUri(meeting.onlineMeetingLink!!) }
                                    ) {
                                        Text("Otvori link", color = PurplePrimary)
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else if (!meeting.location.isNullOrBlank()) {
                                DetailRow(
                                    icon = Icons.Default.LocationOn,
                                    label = "Lokacija",
                                    value = meeting.location!!
                                )
                            }
                        }
                    }

                    // Interests
                    if (meeting.interests.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, Black, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Interesovanja",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    meeting.interests.forEach { interest ->
                                        InterestTag(interest.name, interest.category)
                                    }
                                }
                            }
                        }
                    }

                    if (meeting.participants.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, Black, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "Učesnici (${meeting.currentParticipantsCount}/${meeting.participantsCount})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                meeting.participants.forEach { participant ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onUserClick(participant.userId) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = getImageUrl(participant.picture),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(SoftPurple)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${participant.firstName} ${participant.lastName}",
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                "Pridružio/la se ${formatJoinedDate(participant.joinedAt)}",
                                                fontSize = 12.sp,
                                                color = Color.Gray
                                            )
                                        }

                                        if (participant.userId == meeting.creatorUserId) {
                                            Surface(
                                                color = PurplePrimary.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    "Kreator",
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PurplePrimary
                                                )
                                            }
                                        } else if (meeting.isCreator) {
                                            IconButton(
                                                onClick = {
                                                    userToKick = participant.userId
                                                    showKickDialog = true
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.PersonRemove,
                                                    contentDescription = "Ukloni korisnika",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (participant != meeting.participants.last()) {
                                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                                    }
                                }
                            }
                        }
                    }

                    // Status Messages
                    if (meeting.isFull) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    "Sastanak je popunjen",
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    uiState.actionSuccess?.let { message ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFDFF0D8)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF3C763D))
                                Text(message, color = Color(0xFF3C763D))
                            }
                        }
                    }

                    uiState.error?.let { message ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
                                Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Action Buttons
                    when {
                        meeting.isCreator -> {
                            // Creator can only edit/delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onEditClick,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = PurplePrimary
                                    )
                                ) {
                                    Icon(Icons.Default.Edit, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Izmeni")
                                }
                            }
                        }

                        meeting.isParticipant -> {
                            Button(
                                onClick = { viewModel.leaveMeeting() },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !uiState.isLoading
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color.White
                                    )
                                } else {
                                    Icon(Icons.Default.ExitToApp, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Napusti sastanak", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        !meeting.isFull -> {
                            val isPast = isPastMeeting(meeting.meetingDate, meeting.startTime)

                            if(canJoin) {
                                Button(
                                    onClick = { viewModel.joinMeeting() },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isPast) Color.Gray else PurplePrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !uiState.isLoading && !isPast // ✅ CHANGED: Disable if past
                                ) {
                                    if (uiState.isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(Icons.Default.Group, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isPast) "Sastanak je prošao" else "Pridruži se", // ✅ CHANGED
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sastanak nije pronađen")
                }
            }
        }
    }

    // Delete Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Obriši sastanak?") },
            text = { Text("Ova akcija se ne može poništiti. Svi učesnici će biti obavešteni.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMeeting {
                            showDeleteDialog = false
                            onBackClick()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Obriši")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Otkaži")
                }
            }
        )
    }

    // Kick User Dialog
    if (showKickDialog && userToKick != null) {
        val participantToKick = meeting?.participants?.find { it.userId == userToKick }

        AlertDialog(
            onDismissRequest = {
                showKickDialog = false
                userToKick = null
            },
            icon = {
                Icon(
                    Icons.Default.PersonRemove,
                    null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    "Ukloni korisnika",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Da li ste sigurni da želite da uklonite ${participantToKick?.firstName} ${participantToKick?.lastName} sa sastanka?\n\n" +
                            "Korisnik neće moći ponovo da se pridruži sastanku.",
                    style = TextStyle(lineBreak = LineBreak.Paragraph)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        userToKick?.let { userId ->
                            viewModel.kickUser(userId)
                        }
                        showKickDialog = false
                        userToKick = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Ukloni")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showKickDialog = false
                    userToKick = null
                }) {
                    Text("Otkaži")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                icon,
                null,
                tint = PurplePrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(label, fontSize = 14.sp, color = Color.Gray)
        }
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InterestTag(name: String, category: String) {
    val bgColor = if (category == InterestTagColors.ACADEMIC_CATEGORY)
        YellowAccent
    else
        PurplePrimary

    val textColor = if (category == InterestTagColors.ACADEMIC_CATEGORY)
        Black
    else
        Color.White

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            name,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

// ============================================================================
// INVITATIONS SCREEN
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvitationsScreen(
    viewModelFactory: InvitationsViewModelFactory,
    onMeetingClick: (Long) -> Unit
) {
    val viewModel: InvitationsViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    //val swipeRefreshState = rememberSwipeRefreshState(uiState.isLoading)

    // ✅ FIX FOR BUG 1: Reload invitations when screen becomes visible
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                Log.d("InvitationsScreen", "🔄 Screen RESUMED - reloading invitations")
                viewModel.loadInvitations()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            Log.d("InvitationsScreen", "👋 Removing lifecycle observer")
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Clear messages after showing
    LaunchedEffect(uiState.success, uiState.error) {
        if (uiState.success != null || uiState.error != null) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearMessages()
        }
    }



    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Pozivnice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OffWhite
                )
            )
        },
        containerColor = OffWhite
    ) { paddingValues ->

        PullToRefreshBox (
            isRefreshing = uiState.isLoading,
            onRefresh = { viewModel.loadInvitations() },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                //.padding(paddingValues)
            ) {
                // Status Messages
                uiState.success?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFDFF0D8)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF3C763D))
                            Text(message, color = Color(0xFF3C763D))
                        }
                    }
                }

                uiState.error?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
                            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }

                // Content
                when {
                    uiState.isLoading && uiState.invitations.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PurplePrimary)
                        }
                    }

                    uiState.invitations.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.Gray
                                )
                                Text(
                                    "Nema pozivnica",
                                    fontSize = 18.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.invitations) { invitation ->
                                InvitationCard(
                                    invitation = invitation,
                                    onAccept = { viewModel.respondToInvitation(invitation.id, true) },
                                    onDecline = { viewModel.respondToInvitation(invitation.id, false) },
                                    onIgnore = {viewModel.ignoreInvitation(invitation.id)},
                                    onMeetingClick = { onMeetingClick(invitation.meetingId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvitationCard(
    invitation: MeetingInvitationDto,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onIgnore: () -> Unit,
    onMeetingClick: () -> Unit
) {
    Card(
        onClick = onMeetingClick,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, Black, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header with inviter info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ✅ FIXED: Added ContentScale.Crop to fill the image properly
                    AsyncImage(
                        model = getImageUrl(invitation.invitedByPicture),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftPurple)
                    )
                    Text(
                        invitation.invitedByName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Status badge
                StatusBadge(invitation.status)
            }

            Spacer(Modifier.height(12.dp))

            // Meeting title
            Text(
                invitation.meetingTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Black
            )

            Spacer(Modifier.height(8.dp))

            // Meeting info
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.DateRange,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = PurplePrimary
                    )
                    Text(
                        formatDisplayDate(invitation.meetingDate),
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = PurplePrimary
                    )
                    Text(
                        formatTime(invitation.startTime),
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }

            // Action buttons (only for pending invitations)
            if (invitation.status == "Pending") {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Prvi red: Odbij i Ignoriši
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDecline,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Odbij")
                        }
                        Button(
                            onClick = onIgnore,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Gray
                            )
                        ) {
                            Text("Ignoriši")
                        }
                    }

                    // Drugi red: Prihvati centrirano
                    Button(
                        onClick = onAccept,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurplePrimary
                        )
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prihvati")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (color, text) = when (status) {
        "Accepted" -> Color(0xFF4CAF50) to "PRIHVAĆENO"
        "Declined" -> MaterialTheme.colorScheme.error to "ODBIJENO"
        "Left" -> Color(0xFFFF9800) to "NAPUŠTENO"  // ← ADD THIS LINE (Orange color)
        "Ignored" -> Color.Gray to "IGNORISANO"
        else -> YellowAccent to "NA ČEKANJU"
    }

    Surface(
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// Helper functions
private fun formatDisplayDate(dateString: String): String {
    return try {
        val date = java.time.LocalDate.parse(dateString.take(10))
        date.format(DateTimeFormatter.ofPattern("dd. MMMM yyyy"))
    } catch (e: Exception) {
        dateString
    }
}

private fun formatTime(timeString: String): String {
    return try {
        timeString.take(5) // "HH:mm"
    } catch (e: Exception) {
        timeString
    }
}