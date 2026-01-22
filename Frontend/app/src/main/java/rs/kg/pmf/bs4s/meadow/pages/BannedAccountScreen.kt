// ================================================
// BANNED ACCOUNT SCREEN
// Shown when banned user tries to login
// Place in: pages/BannedAccountScreen.kt
// ================================================

package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.LoginBanResponse
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BannedAccountScreen(
    onBackToLogin: () -> Unit
) {
    var showAppealDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account Suspended") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF44336),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Ban icon
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = "Banned",
                modifier = Modifier.size(80.dp),
                tint = Color(0xFFF44336)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Title
            Text(
                text = "Account Suspended",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF44336)
            )

            Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { showAppealDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Text("Request Account Review")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "If you believe this ban was a mistake, you can request a review.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Back to login
            TextButton(onClick = onBackToLogin) {
                Text("Back to Login")
        }

        // Appeal dialog
        if (showAppealDialog) {
            UnbanRequestDialog(
                onDismiss = { showAppealDialog = false },
                onSuccess = {
                    showAppealDialog = false
                    showSuccessDialog = true
                    coroutineScope.launch {
                        delay(3000)
                        onBackToLogin()
                    }
                }
            )
        }
        // Success dialog sa countdown-om
        if (showSuccessDialog) {
            var countdown by remember { mutableStateOf(3) }

            LaunchedEffect(Unit) {
                while (countdown > 0) {
                    delay(1000)
                    countdown--
                }
            }

            AlertDialog(
                onDismissRequest = { },
                title = { Text("✅ Request Submitted") },
                text = {
                    Text("Redirecting to login in $countdown seconds...")
                },
                confirmButton = {
                    TextButton(onClick = onBackToLogin) {
                        Text("Go Now")
                    }
                }
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, valueColor: Color = Color.Black) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun UnbanRequestDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var appealMessage by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Account Review") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Explain why you believe your account should be unbanned. " +
                            "An administrator will review your request."
                )

                OutlinedTextField(
                    value = appealMessage,
                    onValueChange = { appealMessage = it },
                    label = { Text("Your message") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    enabled = !isSubmitting,
                    placeholder = { Text("I was banned because...") }
                )

                errorMessage?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (appealMessage.isBlank()) {
                        errorMessage = "Please provide a message"
                        return@Button
                    }

                    coroutineScope.launch {
                        isSubmitting = true
                        errorMessage = null
                        try {
                            val response = securityApi.requestUnban(
                                mapOf("message" to appealMessage)
                            )
                            if (response.isSuccessful) {
                                onSuccess()
                            } else {
                                errorMessage = "Failed to submit request"
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Unknown error"
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting && appealMessage.isNotBlank()
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Submit Request")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

private fun formatDate(timestamp: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = sdf.parse(timestamp) ?: return ""
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        timestamp
    }
}