package rs.kg.pmf.bs4s.meadow.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.BlockUserRequest
import rs.kg.pmf.bs4s.meadow.models.ReportUserRequest
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

@Composable
fun ReportUserDialog(
    userId: Long,
    userName: String,
    onDismiss: () -> Unit,
    onReportSuccess: () -> Unit
) {
    var selectedReason by remember { mutableStateOf("Harassment") }
    var description by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    val reportReasons = listOf(
        "Harassment" to "Harassment or bullying",
        "Spam" to "Spam or advertising",
        "Inappropriate" to "Inappropriate content",
        "Fake" to "Fake profile or impersonation",
        "Other" to "Other reason"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $userName") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Why are you reporting this user?")

                // Reason selection
                reportReasons.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedReason == value,
                                onClick = { selectedReason = value }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == value,
                            onClick = { selectedReason = value }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label)
                    }
                }

                // Description field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Additional details (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    enabled = !isSubmitting
                )

                // Error message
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
                    coroutineScope.launch {
                        isSubmitting = true
                        errorMessage = null
                        try {
                            val request = ReportUserRequest(
                                reportedUserId = userId,
                                reason = selectedReason,
                                description = description.ifBlank { null }
                            )
                            val response = securityApi.reportUser(request)
                            if (response.isSuccessful) {
                                onReportSuccess()
                                onDismiss()
                            } else {
                                errorMessage = response.errorBody()?.string()
                                    ?: "Failed to submit report"
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Unknown error"
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Submit Report")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel")
            }
        }
    )
}

// ================================================
// BLOCK USER DIALOG
// Dialog for blocking users
// ================================================

@Composable
fun BlockUserDialog(
    userId: Long,
    userName: String,
    onDismiss: () -> Unit,
    onBlockSuccess: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val securityApi = RetrofitClient.securityService

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Block $userName") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Blocking this user will:")
                Text("• Hide you from their search results")
                Text("• Prevent them from messaging you")
                Text("• Hide their profile from you")

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    enabled = !isSubmitting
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
                    coroutineScope.launch {
                        isSubmitting = true
                        errorMessage = null
                        try {
                            val request = BlockUserRequest(
                                userIdToBlock = userId,
                                reason = reason.ifBlank { null }
                            )
                            val response = securityApi.blockUser(request)
                            if (response.isSuccessful) {
                                onBlockSuccess()
                                onDismiss()
                            } else {
                                errorMessage = "Failed to block user"
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Unknown error"
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text("Block")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel")
            }
        }
    )
}