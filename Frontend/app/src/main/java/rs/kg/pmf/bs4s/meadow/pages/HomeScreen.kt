package rs.kg.pmf.bs4s.meadow.pages

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModel
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.RecommendationState
import rs.kg.pmf.bs4s.meadow.models.RecommendedUserDto
import rs.kg.pmf.bs4s.meadow.models.RecommendedUserInterestDto
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.components.MeetingInviteDialog
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.models.InviteUsersRequest
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

@Composable
fun HomeScreen(
    navController: NavController,
    factory: HomeViewModelFactory
) {
    val viewModel: HomeViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // ✅ This will trigger every time the screen becomes visible (including navigation back)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                Log.d("HomeScreen", "🔄 Screen RESUMED - refreshing recommendations")
                viewModel.loadRecommendations()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            Log.d("HomeScreen", "👋 Removing lifecycle observer")
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhite)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header with logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.meadow_logo),
                    contentDescription = "Meadow Logo",
                    modifier = Modifier.size(80.dp)
                )
            }

            // Title Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Za tebe preporučujemo",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = Black
                )
            }

            // Content based on state
            when (val state = uiState.recommendationState) {
                is RecommendationState.Initial,
                is RecommendationState.Loading -> {
                    LoadingState()
                }
                is RecommendationState.Success -> {
                    RecommendationsList(
                        recommendations = state.recommendations,
                        navController = navController,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.refresh() }
                    )
                }
                is RecommendationState.Error -> {
                    ErrorState(
                        message = state.message,
                        onRetry = { viewModel.retryLoading() }
                    )
                }
                is RecommendationState.NoEmbeddings -> {
                    NoEmbeddingsState(navController = navController)
                }
                is RecommendationState.Empty -> {
                    EmptyState()
                }
            }
        }

        FloatingActionButton(
            onClick = {
                navController.navigate(Routes.Map)
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = YellowAccent,
            contentColor = Black
        ) {
            Icon(
                imageVector = Icons.Default.Place,
                contentDescription = "Mapa",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun LoadingState() {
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
            CircularProgressIndicator(
                color = PurplePrimary,
                modifier = Modifier.size(48.dp),
                strokeWidth = 4.dp
            )
            Text(
                text = "Tražimo najbolje preporuke za tebe...",
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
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
            Text(
                text = "❌",
                fontSize = 48.sp
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(48.dp)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YellowAccent
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = Black,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pokušaj ponovo",
                    color = Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmptyState() {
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
            Text(
                text = "🔍",
                fontSize = 48.sp
            )
            Text(
                text = "Trenutno nema preporuka za tebe",
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Dodaj još interesovanja ili pokušaj kasnije",
                style = MaterialTheme.typography.bodyMedium,
                color = Black.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NoEmbeddingsState(navController: NavController) {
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
            Text(
                text = "🎯",
                fontSize = 48.sp
            )
            Text(
                text = "Dodaj svoja interesovanja",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Da bi dobio/la personalizovane preporuke, potrebno je da odabereš najmanje jedno interesovanje",
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { navController.navigate(Routes.Interests) },
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(48.dp)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Dodaj interesovanja",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun RecommendationsList(
    recommendations: List<RecommendedUserDto>,
    navController: NavController,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Refresh button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier
                    .height(40.dp)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YellowAccent,
                    disabledContainerColor = YellowAccent.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Black,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Osveži",
                        tint = Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Osveži",
                        color = Black,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Recommendations list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(recommendations) { user ->
                RecommendationCard(
                    user = user,
                    onViewProfile = {
                        navController.navigate(Routes.profile(user.id))
                    },
                    onSendInvite = {
                        // Implementacija poziva na sastanak se nalazi u samoj kartici
                    }
                )
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    user: RecommendedUserDto,
    onViewProfile: () -> Unit,
    onSendInvite: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // State for meeting invite dialog
    var showInviteDialog by remember { mutableStateOf(false) }
    var availableMeetings by remember { mutableStateOf<List<MeetingResponse>>(emptyList()) }
    var isLoadingMeetings by remember { mutableStateOf(false) }
    var inviteError by remember { mutableStateOf<String?>(null) }

    // Load available meetings when dialog opens
    LaunchedEffect(showInviteDialog) {
        if (showInviteDialog) {
            isLoadingMeetings = true
            try {
                val response = RetrofitClient.meetingsApi.getMeetingsAvailableForInvite(user.id)
                if (response.isSuccessful && response.body() != null) {
                    availableMeetings = response.body()!!
                }
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error loading available meetings", e)
                inviteError = "Greška pri učitavanju sastanaka"
            } finally {
                isLoadingMeetings = false
            }
        }
    }

    // Show meeting invite dialog
    if (showInviteDialog) {
        MeetingInviteDialog(
            userId = user.id,
            userName = "${user.firstName} ${user.lastName}",
            userPicture = user.picture,
            meetings = availableMeetings,
            isLoading = isLoadingMeetings,
            error = inviteError,
            onDismiss = {
                showInviteDialog = false
                inviteError = null
                availableMeetings = emptyList()
            },
            onInviteToMeeting = { meetingId ->
                coroutineScope.launch {
                    try {
                        val response = RetrofitClient.meetingsApi.inviteUsers(
                            meetingId,
                            InviteUsersRequest(listOf(user.id))
                        )
                        if (response.isSuccessful) {
                            showInviteDialog = false
                            inviteError = null
                            availableMeetings = emptyList()

                            // Show success message
                            snackbarHostState.showSnackbar(
                                message = "Korisnik je uspešno pozvan na sastanak!",
                                duration = SnackbarDuration.Short
                            )
                        } else {
                            inviteError = "Greška pri slanju pozivnice"
                        }
                    } catch (e: Exception) {
                        inviteError = e.message ?: "Greška"
                    }
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = Black,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // User header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile picture
                AsyncImage(
                    model = if (user.picture.isNullOrBlank()) {
                        null
                    } else if (user.picture.startsWith("http")) {
                        user.picture
                    } else {
                        BASE_IMAGE_URL + user.picture
                    },
                    contentDescription = "Profile picture",
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = PurplePrimary,
                            shape = CircleShape
                        ),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(id = R.drawable.meadow_logo),
                    error = painterResource(id = R.drawable.meadow_logo)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // User info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${user.firstName} ${user.lastName}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = Black
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = user.facultyName.ifEmpty { "Unknown Faculty" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = Black.copy(alpha = 0.7f)
                    )

                    Text(
                        text = user.studyProgramName.ifEmpty { "Unknown Program" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Black.copy(alpha = 0.6f)
                    )
                }
            }

            // Match reasons section
            if (user.matchReasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "✨",
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Zašto se podudarate:",
                                style = MaterialTheme.typography.labelMedium,
                                color = Black.copy(alpha = 0.8f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        user.matchReasons.forEach { reason ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "•",
                                    color = PurplePrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Black.copy(alpha = 0.7f),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // Interest tags
            if (user.interests.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                InterestTagsFlowRow(interests = user.interests)
            }

            // Action buttons
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // View profile button
                Button(
                    onClick = onViewProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(
                            width = 2.dp,
                            color = Black,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurplePrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Vidi profil",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }

                // Send invite button - removed, replaced with meeting invite
                Button(
                    onClick = { showInviteDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(
                            width = 2.dp,
                            color = Black,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowAccent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        tint = Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pozovi",
                        color = Black,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    // Snackbar host for success messages
    SnackbarHost(hostState = snackbarHostState)
}

@Composable
private fun InterestTagsFlowRow(interests: List<RecommendedUserInterestDto>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        interests.take(6).forEach { interest ->
            RecommendationInterestTag(interest = interest)
        }

        if (interests.size > 6) {
            Surface(
                color = Color.LightGray,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .height(24.dp)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(6.dp)
                    )
            ) {
                Text(
                    text = "+${interests.size - 6}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = Black,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RecommendationInterestTag(interest: RecommendedUserInterestDto) {
    val isAcademic = interest.category.equals("Akademska", ignoreCase = true)

    val backgroundColor = if (isAcademic) YellowAccent else PurplePrimary
    val textColor = if (isAcademic) Black else Color.White

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .height(24.dp)
            .border(
                width = 2.dp,
                color = Black,
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        Text(
            text = interest.name.ifEmpty { "" },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}