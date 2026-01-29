package rs.kg.pmf.bs4s.meadow.pages.admin

import androidx.compose.foundation.clickable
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
import rs.kg.pmf.bs4s.meadow.models.AdminUnbanRequest
import rs.kg.pmf.bs4s.meadow.models.ReviewUnbanRequestRequest
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUnbanRequestsScreen(navController: NavController) {
    var requests by remember { mutableStateOf<List<AdminUnbanRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedRequest by remember { mutableStateOf<AdminUnbanRequest?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    fun loadRequests() {
        coroutineScope.launch {
            isLoading = true
            try {
                val response = securityApi.getAdminUnbanRequests(status = null)
                if (response.isSuccessful) {
                    requests = response.body()?.requests ?: emptyList()
                } else {
                    errorMessage = "Greška pri učitavanju zahteva"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Nepoznata greška"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRequests()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Zahtevi za odbanovanje") },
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
                        Button(onClick = { loadRequests() }) {
                            Text("Pokušaj ponovo")
                        }
                    }
                }
                requests.isEmpty() -> {
                    Text(
                        "Nema zahteva za odbanovanje",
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
                        items(requests) { request ->
                            UnbanRequestItem(
                                request = request,
                                onClick = { selectedRequest = request }
                            )
                        }
                    }
                }
            }
        }

        // Request details dialog
        selectedRequest?.let { request ->
            UnbanRequestDetailsDialog(
                request = request,
                onDismiss = { selectedRequest = null },
                onUpdate = {
                    selectedRequest = null
                    loadRequests()
                }
            )
        }
    }
}

@Composable
fun UnbanRequestItem(
    request: AdminUnbanRequest,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = if (request.status == "Pending") {
            CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4))
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${request.user.firstName} ${request.user.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    request.user.email?.let {
                        Text(it, fontSize = 12.sp, color = Color.Gray)
                    }
                }

                RequestStatusChip(status = request.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            val banTypeText = if (request.ban.banType == "AutoBan") "Auto ban" else "Ručni ban"
            Text(
                "Tip bana: $banTypeText",
                fontSize = 14.sp
            )
            Text(
                "Razlog bana: ${request.ban.reason}",
                fontSize = 12.sp,
                color = Color.Gray,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Zahtev: ${request.requestMessage}",
                fontSize = 12.sp,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Zatraženo ${formatTime(request.requestedAt)}",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun UnbanRequestDetailsDialog(
    request: AdminUnbanRequest,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit
) {
    var response by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    fun processRequest(approved: Boolean) {
        if (response.isBlank()) {
            return
        }

        coroutineScope.launch {
            isProcessing = true
            try {
                val reviewRequest = ReviewUnbanRequestRequest(
                    approved = approved,
                    response = response
                )
                val result = securityApi.reviewUnbanRequest(request.requestId, reviewRequest)
                if (result.isSuccessful) {
                    onUpdate()
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                isProcessing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detalji zahteva za odbanovanje") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Korisnik:", fontWeight = FontWeight.Bold)
                    Text("${request.user.firstName} ${request.user.lastName}")
                    request.user.email?.let {
                        Text(it, fontSize = 12.sp, color = Color.Gray)
                    }
                }

                item { Divider() }

                item {
                    val banTypeText = if (request.ban.banType == "AutoBan") "Auto ban" else "Ručni ban"
                    Text("Detalji bana:", fontWeight = FontWeight.Bold)
                    Text("Tip: $banTypeText")
                    Text("Razlog: ${request.ban.reason}")
                    Text("Banovan: ${formatTime(request.ban.bannedAt)}", fontSize = 12.sp, color = Color.Gray)
                }

                item { Divider() }

                item {
                    Text("Poruka korisnika:", fontWeight = FontWeight.Bold)
                    Text(request.requestMessage)
                }

                item { Divider() }

                if (request.status == "Pending") {
                    item {
                        Text("Vaš odgovor:", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = response,
                            onValueChange = { response = it },
                            label = { Text("Odgovor korisniku") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 4,
                            enabled = !isProcessing,
                            placeholder = { Text("Objasni svoju odluku...") }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { processRequest(true) },
                                modifier = Modifier.weight(1f),
                                enabled = !isProcessing && response.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4CAF50)
                                )
                            ) {
                                if (isProcessing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text("Odobri")
                                }
                            }

                            Button(
                                onClick = { processRequest(false) },
                                modifier = Modifier.weight(1f),
                                enabled = !isProcessing && response.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF44336)
                                )
                            ) {
                                Text("Odbij")
                            }
                        }
                    }
                } else {
                    item {
                        val statusText = when (request.status) {
                            "Approved" -> "Odobreno"
                            "Rejected" -> "Odbijeno"
                            else -> request.status
                        }
                        Text("Status: $statusText", fontWeight = FontWeight.Bold)
                        request.reviewedAt?.let {
                            Text("Pregledano: ${formatTime(it)}", fontSize = 12.sp, color = Color.Gray)
                        }
                        request.adminResponse?.let {
                            Text("Admin odgovor:", fontWeight = FontWeight.Bold)
                            Text(it)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Zatvori")
            }
        }
    )
}

@Composable
fun RequestStatusChip(status: String) {
    val (displayText, color) = when (status) {
        "Pending" -> "Na čekanju" to Color(0xFFFF9800)
        "Approved" -> "Odobreno" to Color(0xFF4CAF50)
        "Rejected" -> "Odbijeno" to Color(0xFFF44336)
        else -> status to Color.Gray
    }

    AssistChip(
        onClick = {},
        label = { Text(displayText, fontSize = 11.sp) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = color.copy(alpha = 0.2f),
            labelColor = color
        )
    )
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