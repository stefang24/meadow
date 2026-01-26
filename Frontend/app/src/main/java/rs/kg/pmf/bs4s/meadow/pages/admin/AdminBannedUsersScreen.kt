package rs.kg.pmf.bs4s.meadow.pages.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.AdminBannedUser
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBannedUsersScreen(navController: NavController) {
    var bannedUsers by remember { mutableStateOf<List<AdminBannedUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    fun loadBannedUsers() {
        coroutineScope.launch {
            isLoading = true
            try {
                val response = securityApi.getAdminBannedUsers()
                if (response.isSuccessful) {
                    bannedUsers = response.body()?.bannedUsers ?: emptyList()
                } else {
                    errorMessage = "Greška pri učitavanju banovanih korisnika"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Nepoznata greška"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadBannedUsers()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Banovani korisnici") },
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
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(errorMessage!!, color = Color.Red)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { loadBannedUsers() }) {
                            Text("Pokušaj ponovo")
                        }
                    }
                }
                bannedUsers.isEmpty() -> {
                    Text(
                        "Nema banovanih korisnika",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.Gray
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bannedUsers) { bannedUser ->
                            BannedUserItem(bannedUser = bannedUser)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BannedUserItem(bannedUser: AdminBannedUser) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFEBEE) // Light red background
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // User info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${bannedUser.user.firstName} ${bannedUser.user.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    bannedUser.user.email?.let {
                        Text(it, fontSize = 12.sp, color = Color.Gray)
                    }
                }

                // Ban type chip
                val banTypeText = if (bannedUser.banType == "AutoBan") "Auto ban" else "Ručni ban"
                AssistChip(
                    onClick = {},
                    label = { Text(banTypeText, fontSize = 11.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (bannedUser.banType == "AutoBan") {
                            Color(0xFFFF9800)
                        } else {
                            Color(0xFFF44336)
                        },
                        labelColor = Color.White
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Ban reason
            Text(
                "Razlog:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                bannedUser.reason,
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Ban info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Banovan:",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Text(
                        formatTime(bannedUser.bannedAt),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                bannedUser.bannedBy?.let { bannedBy ->
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "Banovao:",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        Text(
                            "${bannedBy.firstName} ${bannedBy.lastName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Expiration
            bannedUser.expiresAt?.let { expiresAt ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Ističe: ${formatTime(expiresAt)}",
                    fontSize = 11.sp,
                    color = Color(0xFFFF5722)
                )
            } ?: run {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Trajni ban",
                    fontSize = 11.sp,
                    color = Color.Red,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun formatTime(timestamp: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = sdf.parse(timestamp) ?: return ""
        SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        ""
    }
}