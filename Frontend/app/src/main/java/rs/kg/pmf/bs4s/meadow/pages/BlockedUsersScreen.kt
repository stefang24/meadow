package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.models.BlockedUser
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedUsersScreen(navController: NavController) {
    var blockedUsers by remember { mutableStateOf<List<BlockedUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showUnblockDialog by remember { mutableStateOf<BlockedUser?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    // Load blocked users
    LaunchedEffect(Unit) {
        isLoading = true
        try {
            val response = securityApi.getBlockedUsers()
            if (response.isSuccessful) {
                blockedUsers = response.body()?.blockedUsers ?: emptyList()
            } else {
                errorMessage = "Greška pri učitavanju blokiranih korisnika"
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: "Nepoznata greška"
        } finally {
            isLoading = false
        }
    }

    // Unblock user function
    fun unblockUser(user: BlockedUser) {
        coroutineScope.launch {
            try {
                val response = securityApi.unblockUser(
                    mapOf("userIdToUnblock" to user.userId)
                )
                if (response.isSuccessful) {
                    // Remove from list
                    blockedUsers = blockedUsers.filter { it.blockId != user.blockId }
                    showUnblockDialog = null
                } else {
                    errorMessage = "Greška pri odblokiranju korisnika"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Nepoznata greška"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Blokirani korisnici") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Nazad",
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
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(errorMessage!!, color = Color.Red)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { navController.popBackStack() }) {
                            Text("Nazad")
                        }
                    }
                }
                blockedUsers.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Block,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Nema blokiranih korisnika",
                            fontSize = 18.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Korisnici koje blokirate će se pojaviti ovde",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(blockedUsers) { user ->
                            BlockedUserItem(
                                user = user,
                                navController,
                                onUnblock = { showUnblockDialog = user }
                            )
                        }
                    }
                }
            }
        }

        // Unblock confirmation dialog
        showUnblockDialog?.let { user ->
            AlertDialog(
                onDismissRequest = { showUnblockDialog = null },
                title = { Text("Odblokiraj korisnika") },
                text = {
                    Text("Da li si siguran da želiš da odblokiraš ${user.firstName} ${user.lastName}?")
                },
                confirmButton = {
                    TextButton(onClick = { unblockUser(user) }) {
                        Text("Odblokiraj")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUnblockDialog = null }) {
                        Text("Otkaži")
                    }
                }
            )
        }
    }
}

@Composable
fun BlockedUserItem(
    user: BlockedUser,
    navController: NavController,
    onUnblock: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // User avatar
            AsyncImage(
                model = if (user.picture?.startsWith("http") == true) {
                    user.picture
                } else {
                    BASE_IMAGE_URL + user.picture
                },
                contentDescription = "Avatar",
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable {
                        navController.navigate(Routes.profile(user.userId))
                    },
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            // User info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        navController.navigate(Routes.profile(user.userId))
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Blokiran ${formatBlockedTime(user.blockedAt)}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                user.reason?.let { reason ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reason,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1
                    )
                }
            }

            // Unblock button
            TextButton(onClick = onUnblock) {
                Text("Odblokiraj")
            }
        }
    }
}

private fun formatBlockedTime(timestamp: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = sdf.parse(timestamp) ?: return ""
        val now = Date()
        val diff = now.time - date.time

        val days = diff / (1000 * 60 * 60 * 24)
        val hours = diff / (1000 * 60 * 60)
        val minutes = diff / (1000 * 60)

        when {
            days > 0 -> "pre $days ${if (days > 1) "dana" else "dan"}"
            hours > 0 -> "pre $hours ${if (hours > 1) "sati" else "sat"}"
            minutes > 0 -> "pre $minutes ${if (minutes > 1) "minuta" else "minut"}"
            else -> "Upravo sada"
        }
    } catch (e: Exception) {
        ""
    }
}