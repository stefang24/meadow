package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import rs.kg.pmf.bs4s.meadow.Views.MeetingDetailsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingDetailsScreen(
    viewModel: MeetingDetailsViewModel,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val meeting = viewModel.meeting
    val uriHandler = LocalUriHandler.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalji sastanka") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Nazad")
                    }
                },
                actions = {
                    if (meeting?.isCreator == true) {
                        IconButton(onClick = onEditClick) {
                            Icon(Icons.Default.Edit, "Izmeni")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, "Obriši")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->

        if (viewModel.isLoading && meeting == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (meeting != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {

                // NASLOV
                Text(
                    text = meeting.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(24.dp))

                // INFO KARTICA
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InfoRow(
                            Icons.Default.Event,
                            viewModel.getActivityName(meeting.activityTypeId)
                        )
                        InfoRow(
                            Icons.Default.Schedule,
                            "${meeting.startTime} – ${meeting.endTime}"
                        )
                        InfoRow(
                            Icons.Default.Group,
                            "${meeting.currentParticipantsCount}/${meeting.participantsCount} učesnika"
                        )

                        if (meeting.isOnline && !meeting.onlineMeetingLink.isNullOrBlank()) {
                            InfoRowClickable(
                                Icons.Default.Videocam,
                                "Online sastanak - Klikni za link",
                                onClick = { uriHandler.openUri(meeting.onlineMeetingLink) }
                            )
                        } else if (!meeting.location.isNullOrBlank()) {
                            InfoRow(Icons.Default.LocationOn, meeting.location)
                        }

                        if (meeting.isCreator) {
                            HorizontalDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Vi ste kreator",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // STATUS
                if (meeting.isFull) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                "Sastanak je popunjen",
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // SUCCESS/ERROR PORUKE
                viewModel.actionSuccess?.let {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(it, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                viewModel.error?.let {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Error,
                                null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(it, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                Spacer(Modifier.weight(1f))

                // AKCIJA DUGMAD
                when {
                    meeting.isCreator -> {
                        // Kreator ne može da napusti
                        OutlinedButton(
                            onClick = onEditClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Edit, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Izmeni sastanak")
                        }
                    }
                    meeting.isParticipant -> {
                        Button(
                            onClick = { viewModel.leaveMeeting() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            ),
                            enabled = !viewModel.isLoading
                        ) {
                            Icon(Icons.Default.ExitToApp, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Napusti sastanak")
                        }
                    }
                    !meeting.isFull -> {
                        Button(
                            onClick = { viewModel.joinMeeting() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !viewModel.isLoading
                        ) {
                            Icon(Icons.Default.Group, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Pridruži se sastanku")
                        }
                    }
                }
            }
        } else if (viewModel.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(viewModel.error ?: "Greška")
            }
        }
    }

    // DELETE DIALOG
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Delete, null) },
            title = { Text("Obriši sastanak?") },
            text = { Text("Ova akcija se ne može poništiti.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMeeting {
                            showDeleteDialog = false
                            onBackClick()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Obriši")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Otkaži")
                }
            }
        )
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun InfoRowClickable(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
        }
    }
}