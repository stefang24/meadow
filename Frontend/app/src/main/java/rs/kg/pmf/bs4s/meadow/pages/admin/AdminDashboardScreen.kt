package rs.kg.pmf.bs4s.meadow.pages.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.models.AdminStats
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(navController: NavController) {
    var stats by remember { mutableStateOf<AdminStats?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    // Load stats
    LaunchedEffect(Unit) {
        isLoading = true
        try {
            val response = securityApi.getAdminStats()
            if (response.isSuccessful) {
                stats = response.body()
            } else {
                errorMessage = "Greška pri učitavanju statistike"
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: "Nepoznata greška"
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin kontrolna tabla") },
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
                        Button(onClick = { navController.popBackStack() }) {
                            Text("Nazad")
                        }
                    }
                }
                stats != null -> {
                    AdminDashboardContent(
                        stats = stats!!,
                        navController = navController
                    )
                }
            }
        }
    }
}

@Composable
fun AdminDashboardContent(
    stats: AdminStats,
    navController: NavController
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overview stats
        item {
            Text(
                "Pregled",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Ukupno korisnika",
                    value = stats.users.total.toString(),
                    icon = Icons.Default.People,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Banovani korisnici",
                    value = stats.users.banned.toString(),
                    icon = Icons.Default.Block,
                    color = Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Ukupno prijava",
                    value = stats.reports.total.toString(),
                    icon = Icons.Default.Report,
                    color = Color(0xFFFF9800),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Prijave na čekanju",
                    value = stats.reports.pending.toString(),
                    icon = Icons.Default.PendingActions,
                    color = Color(0xFF2196F3),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Management sections
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Upravljanje",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            AdminMenuCard(
                title = "Upravljaj prijavama",
                subtitle = "${stats.reports.pending} na čekanju",
                icon = Icons.Default.Report,
                onClick = { navController.navigate("admin_reports") }
            )
        }

        item {
            AdminMenuCard(
                title = "Banovani korisnici",
                subtitle = "${stats.bans.total} ukupno (${stats.bans.autoBans} auto, ${stats.bans.manualBans} ručno)",
                icon = Icons.Default.Block,
                onClick = { navController.navigate("admin_banned_users") }
            )
        }

        item {
            AdminMenuCard(
                title = "Zahtevi za odbanovanje",
                subtitle = "${stats.unbanRequests.pending} na čekanju",
                icon = Icons.Default.VerifiedUser,
                onClick = { navController.navigate("admin_unban_requests") }
            )
        }

        // Top reported users
        if (stats.topReportedUsers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Najviše prijavljeni korisnici",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            items(stats.topReportedUsers.take(5)) { user ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navController.navigate(Routes.ProfileBase + "/${user.userId}")
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${user.firstName} ${user.lastName}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${user.reportCount} prijava",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        if (user.isBanned) {
                            AssistChip(
                                onClick = {},
                                label = { Text("Banovan") },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFFF44336),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                title,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun AdminMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    subtitle,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
}