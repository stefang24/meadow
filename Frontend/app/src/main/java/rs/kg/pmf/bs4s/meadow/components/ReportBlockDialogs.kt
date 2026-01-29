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
        "Uznemiravanje ili maltretiranje" to "Uznemiravanje ili maltretiranje",
        "Spam ili reklamiranje" to "Spam ili reklamiranje",
        "Neprikladan sadržaj" to "Neprikladan sadržaj",
        "Lažni profil ili lažno predstavljanje" to "Lažni profil ili lažno predstavljanje",
        "Drugi razlog" to "Drugi razlog"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Prijavi $userName") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Zašto prijavljuješ ovog korisnika?")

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
                    label = { Text("Dodatni detalji (opciono)") },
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
                                    ?: "Greška pri slanju prijave"
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Nepoznata greška"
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
                    Text("Pošalji prijavu")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Otkaži")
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
        title = { Text("Blokiraj $userName") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Blokiranje ovog korisnika će:")
                Text("• Sakriti te iz njihovih rezultata pretrage")
                Text("• Sprečiti ih da ti šalju poruke i ukloniti čet")
                Text("• Sakriti njihov profil od tebe")

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Razlog (opciono)") },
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
                                errorMessage = "Greška pri blokiranju korisnika"
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Nepoznata greška"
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
                    Text("Blokiraj")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Otkaži")
            }
        }
    )
}