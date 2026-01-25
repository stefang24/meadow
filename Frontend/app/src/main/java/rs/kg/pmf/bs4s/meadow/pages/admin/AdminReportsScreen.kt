package rs.kg.pmf.bs4s.meadow.pages.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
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
import rs.kg.pmf.bs4s.meadow.models.AdminReport
import rs.kg.pmf.bs4s.meadow.models.UpdateReportRequest
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReportsScreen(navController: NavController) {
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var selectedReport by remember { mutableStateOf<AdminReport?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    // Load reports
    fun loadReports() {
        coroutineScope.launch {
            isLoading = true
            try {
                val response = securityApi.getAdminReports(filterStatus)
                if (response.isSuccessful) {
                    reports = response.body()?.reports ?: emptyList()
                } else {
                    errorMessage = "Failed to load reports"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unknown error"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(filterStatus) {
        loadReports()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Reports") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All") },
                            onClick = {
                                filterStatus = null
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Pending") },
                            onClick = {
                                filterStatus = "Pending"
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Under Review") },
                            onClick = {
                                filterStatus = "UnderReview"
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Resolved") },
                            onClick = {
                                filterStatus = "Resolved"
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Dismissed") },
                            onClick = {
                                filterStatus = "Dismissed"
                                showFilterMenu = false
                            }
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
                        Button(onClick = { loadReports() }) {
                            Text("Retry")
                        }
                    }
                }
                reports.isEmpty() -> {
                    Text(
                        "No reports found",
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
                        items(reports) { report ->
                            AdminReportItem(
                                report = report,
                                onClick = { selectedReport = report }
                            )
                        }
                    }
                }
            }
        }

        // Report details dialog
        selectedReport?.let { report ->
            AdminReportDetailsDialog(
                report = report,
                onDismiss = { selectedReport = null },
                onUpdate = {
                    selectedReport = null
                    loadReports()
                }
            )
        }
    }
}

@Composable
fun AdminReportItem(
    report: AdminReport,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Reported: ${report.reportedUser.firstName} ${report.reportedUser.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "By: ${report.reporter.firstName} ${report.reporter.lastName}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                StatusChip(status = report.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Reason
            Text(
                "Reason: ${report.reason}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )

            report.description?.let { desc ->
                Text(
                    desc,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatReportTime(report.reportedAt),
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                if (report.reportedUser.isBanned) {
                    Text(
                        "User is BANNED",
                        fontSize = 11.sp,
                        color = Color.Red,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        "${report.reportedUser.reportCount} reports",
                        fontSize = 11.sp,
                        color = Color.Red
                    )
                }
            }
        }
    }
}

@Composable
fun AdminReportDetailsDialog(
    report: AdminReport,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit
) {
    var newStatus by remember { mutableStateOf(report.status) }
    var adminNotes by remember { mutableStateOf(report.adminNotes ?: "") }
    var isUpdating by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Details") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Reported User:", fontWeight = FontWeight.Bold)
                    Text("${report.reportedUser.firstName} ${report.reportedUser.lastName}")
                    Text(report.reportedUser.email, fontSize = 12.sp, color = Color.Gray)
                    Text("Total Reports: ${report.reportedUser.reportCount}", color = Color.Red)
                    if (report.reportedUser.isBanned) {
                        Text("STATUS: BANNED", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Divider()
                }

                item {
                    Text("Reporter:", fontWeight = FontWeight.Bold)
                    Text("${report.reporter.firstName} ${report.reporter.lastName}")
                    report.reporter.email?.let {
                        Text(it, fontSize = 12.sp, color = Color.Gray)
                    }
                }

                item {
                    Divider()
                }

                item {
                    Text("Reason:", fontWeight = FontWeight.Bold)
                    Text(report.reason)
                }

                report.description?.let { desc ->
                    item {
                        Text("Description:", fontWeight = FontWeight.Bold)
                        Text(desc)
                    }
                }

                item {
                    Divider()
                }

                item {
                    Text("Update Status:", fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = newStatus == "UnderReview",
                            onClick = { newStatus = "UnderReview" },
                            label = { Text("Under Review") }
                        )
                        FilterChip(
                            selected = newStatus == "Resolved",
                            onClick = { newStatus = "Resolved" },
                            label = { Text("Resolved") }
                        )
                        FilterChip(
                            selected = newStatus == "Dismissed",
                            onClick = { newStatus = "Dismissed" },
                            label = { Text("Dismissed") }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = adminNotes,
                        onValueChange = { adminNotes = it },
                        label = { Text("Admin Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        enabled = !isUpdating
                    )
                }

                item {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isUpdating = true
                                try {
                                    val request = UpdateReportRequest(
                                        status = newStatus,
                                        adminNotes = adminNotes.ifBlank { null }
                                    )
                                    val response = securityApi.updateReport(report.reportId, request)
                                    if (response.isSuccessful) {
                                        onUpdate()
                                    }
                                } catch (e: Exception) {
                                    // Handle error
                                } finally {
                                    isUpdating = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isUpdating && newStatus != report.status
                    ) {
                        if (isUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Update Report")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun StatusChip(status: String) {
    val color = when (status) {
        "Pending" -> Color(0xFFFF9800)
        "UnderReview" -> Color(0xFF2196F3)
        "Resolved" -> Color(0xFF4CAF50)
        "Dismissed" -> Color(0xFF9E9E9E)
        else -> Color.Gray
    }

    AssistChip(
        onClick = {},
        label = { Text(status, fontSize = 11.sp) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = color.copy(alpha = 0.2f),
            labelColor = color
        )
    )
}

private fun formatReportTime(timestamp: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = sdf.parse(timestamp) ?: return ""
        SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        ""
    }
}