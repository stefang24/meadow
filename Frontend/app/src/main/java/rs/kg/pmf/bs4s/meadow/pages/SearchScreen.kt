package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.models.InterestLookupDto
import rs.kg.pmf.bs4s.meadow.models.UserSearchResponseDto
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModel
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.ui.theme.*

@Composable
fun SearchScreen(
    navController: NavController,
    factory: SearchViewModelFactory
) {
    val viewModel: SearchViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    var isFilterExpanded by remember { mutableStateOf(false) }

    // Infinite scroll
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastIndex ->
                if (lastIndex != null &&
                    lastIndex >= uiState.searchResults.size - 3 &&
                    !uiState.isLoading &&
                    uiState.hasMorePages
                ) {
                    viewModel.loadNextPage()
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhite)
    ) {
        // Collapsible Header with Filter Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            // Header - Clickable to expand/collapse
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isFilterExpanded = !isFilterExpanded }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pretraga i Filteri",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = Black
                )

                Icon(
                    imageVector = if (isFilterExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isFilterExpanded) "Zatvori filtere" else "Otvori filtere",
                    tint = Black
                )
            }

            // Collapsible Filter Section
            AnimatedVisibility(
                visible = isFilterExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                FilterSection(
                    viewModel = viewModel,
                    onFiltersApplied = {
                        isFilterExpanded = false
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Results Header
        Text(
            text = "Rezultati pretrage (učitano: ${uiState.searchResults.size} / ${uiState.totalResults})",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = Black,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Error message
        if (uiState.error != null) {
            Text(
                text = uiState.error!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Results List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(uiState.searchResults, key = { it.id }) { user ->
                UserResultCard(user = user, onClick = {
                    navController.navigate(Routes.profile(user.id))
                })
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Loading indicator
            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = PurplePrimary,
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 4.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Učitavanje još rezultata...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Black,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // End of results indicator
            if (!uiState.hasMorePages && uiState.searchResults.isNotEmpty() && !uiState.isLoading) {
                item {
                    Text(
                        text = "Kraj rezultata",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Black.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun UserResultCard(user: UserSearchResponseDto, onClick: () -> Unit) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Profile Picture with border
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
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // User Info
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
                        text = user.universityName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = Black.copy(alpha = 0.7f)
                    )

                    Text(
                        text = user.facultyName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = Black.copy(alpha = 0.7f)
                    )
                }
            }

            // Interest Tags
            if (user.interests.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                InterestTagsRow(interests = user.interests)
            }

            // View Profile Button with border
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurplePrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "Vidi profil",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun InterestTagsRow(interests: List<InterestLookupDto>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        interests.forEach { interest ->
            InterestTag(interest = interest)
        }
    }
}

@Composable
fun InterestTag(interest: InterestLookupDto) {
    val isAcademic = interest.category.equals(InterestTagColors.ACADEMIC_CATEGORY, ignoreCase = true)

    val backgroundColor = if (isAcademic) InterestTagColors.Academic else InterestTagColors.Other
    val textColor = if (isAcademic) InterestTagColors.AcademicText else InterestTagColors.OtherText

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
            text = interest.name,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}