package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModelFactory
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import java.time.LocalDate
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeetingsListScreen(
    viewModelFactory: MeetingsListViewModelFactory,
    onCreateMeetingClick: () -> Unit,
    onMeetingClick: (Long) -> Unit
) {
    val viewModel: MeetingsListViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState
    val selectedTab by viewModel.selectedTab

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(selectedTab) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Sastanci",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OffWhite
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateMeetingClick,
                containerColor = PurplePrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, "Kreiraj sastanak")
            }
        },
        containerColor = OffWhite
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = OffWhite,
                contentColor = PurplePrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = PurplePrimary,
                        height = 3.dp
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    text = { Text("Javni", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text("Moji", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    text = { Text("Pridruženi", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal, maxLines = 1) }
                )
            }

            // Content
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PurplePrimary)
                    }
                }

                uiState.error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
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
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                uiState.error ?: "Greška",
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary
                                )
                            ) {
                                Text("Pokušaj ponovo")
                            }
                        }
                    }
                }

                uiState.meetings.isEmpty() -> {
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
                                Icons.Default.Event,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = Color.Gray
                            )
                            Text(
                                "Nema dostupnih sastanaka",
                                fontSize = 18.sp,
                                color = Color.Gray
                            )
                            if (selectedTab == 0) {
                                Button(
                                    onClick = onCreateMeetingClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurplePrimary
                                    )
                                ) {
                                    Icon(Icons.Default.Add, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Kreiraj prvi sastanak")
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(uiState.meetings) { meeting ->
                            MeetingCard(meeting = meeting, onClick = { onMeetingClick(meeting.id) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MeetingCard(meeting: MeetingResponse, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, Black, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header with creator info and status badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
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
                    Text(
                        meeting.creatorName ?: "Nepoznato",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Status badges - ✅ FIXED: Using FlowRow to prevent wrapping issues
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.wrapContentWidth()
                ) {
                    // Full badge
                    if (meeting.isFull) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "PUNO",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1
                            )
                        }
                    }

                    // Past meeting badge
                    if (isPastMeeting(meeting.meetingDate, meeting.startTime)) {
                        Surface(
                            color = Color.Gray.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "ZAVRŠENO",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                maxLines = 1
                            )
                        }
                    }

                    // ✅ UPDATED: Enhanced invitation status badges with IZAŠAO status
                    when (meeting.myInvitationStatus) {
                        "Pending" -> {
                            Surface(
                                color = YellowAccent.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "POZVAN/A",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF57C00),
                                    maxLines = 1
                                )
                            }
                        }
                        "Left" -> {  // ✅ ADDED
                            Surface(
                                color = Color.Gray.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "IZAŠAO",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Title
            Text(
                meeting.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Black
            )

            Spacer(Modifier.height(12.dp))

            // Meeting info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoChip(
                    icon = Icons.Default.DateRange,
                    text = formatDate(meeting.meetingDate)
                )
                InfoChip(
                    icon = Icons.Default.Schedule,
                    text = formatTime(meeting.startTime)
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoChip(
                    icon = if (meeting.isOnline) Icons.Default.Videocam else Icons.Default.LocationOn,
                    text = if (meeting.isOnline) "Online" else (meeting.location ?: "Lokacija")
                )
                InfoChip(
                    icon = Icons.Default.Group,
                    text = "${meeting.currentParticipantsCount}/${meeting.participantsCount}"
                )
            }

            // ✅ FIXED: Interests with proper wrapping using FlowRow
            if (meeting.interests.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    meeting.interests.take(3).forEach { interest ->
                        InterestTag(interest.name, interest.category)
                    }
                    if (meeting.interests.size > 3) {
                        Surface(
                            color = Color.LightGray,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "+${meeting.interests.size - 3}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = PurplePrimary
        )
        Text(
            text,
            fontSize = 13.sp,
            color = Color.Gray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatDate(dateString: String): String {
    return try {
        val date = LocalDate.parse(dateString.take(10))
        date.format(DateTimeFormatter.ofPattern("dd MMM"))
    } catch (e: Exception) {
        dateString.take(10)
    }
}

private fun formatTime(timeString: String): String {
    return try {
        timeString.take(5) // "HH:mm"
    } catch (e: Exception) {
        timeString
    }
}