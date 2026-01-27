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
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModel
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.RecommendationState
import rs.kg.pmf.bs4s.meadow.models.RecommendedUserDto
import rs.kg.pmf.bs4s.meadow.models.RecommendedUserInterestDto
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.config.Routes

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
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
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
                text = "👤",
                fontSize = 48.sp
            )
            Text(
                text = "Molimo te da dovršiš svoj profil i izabereš interesovanja kako bismo mogli da ti preporučimo studente sa sličnim interesima!",
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Button(
                onClick = {
                    navController.navigate("InterestSelectionScreen")
                },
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
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "Izaberi interesovanja",
                    color = Color.White,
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
                text = "Trenutno nema preporuka koje odgovaraju tvom profilu. Pokušaj malo kasnije!",
                style = MaterialTheme.typography.bodyLarge,
                color = Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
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
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(recommendations, key = { it.id }) { user ->
                RecommendationCard(
                    user = user,
                    onViewProfile = {
                        // ✅ Navigate to user profile
                        navController.navigate(Routes.profile(user.id))
                    },
                    onSendInvite = {
                        // TODO: Open chat or send invite
                    }
                )
            }
        }

        // FAB buttons (Map and Refresh)
        if (!isRefreshing) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Map button
                FloatingActionButton(
                    onClick = {
                        navController.navigate(Routes.Map)
                    },
                    containerColor = YellowAccent,
                    contentColor = Black
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "Map",
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Refresh button
                FloatingActionButton(
                    onClick = onRefresh,
                    containerColor = PurplePrimary,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Show loading indicator when refreshing
        if (isRefreshing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = Color.White,
                    strokeWidth = 4.dp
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = Black,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header with profile picture and info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Profile picture
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .border(
                            width = 2.dp,
                            color = Black,
                            shape = CircleShape
                        )
                ) {
                    AsyncImage(
                        model = if (user.picture?.startsWith("http") == true) {
                            user.picture
                        } else {
                            BASE_IMAGE_URL + user.picture
                        },
                        contentDescription = "Profile picture",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        //error = painterResource(id = R.drawable.meadow_logo)
                    )
                }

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

                // Send invite button
                Button(
                    onClick = onSendInvite,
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
                    Text(
                        text = "Pošalji poziv",
                        color = Black,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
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