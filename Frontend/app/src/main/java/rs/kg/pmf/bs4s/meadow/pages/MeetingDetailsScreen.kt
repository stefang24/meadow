package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingDetailsScreen(
    meetingId: Long,
    onBackClick: () -> Unit,
    onJoinClick: () -> Unit = {} // za sad dummy
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalji sastanka") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Nazad")
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Studiranje za KTS",
                    style = MaterialTheme.typography.titleLarge
                )

                InfoRow(Icons.Default.Event, "Učenje")
                InfoRow(Icons.Default.Schedule, "Danas • 10:00 – 14:00")
                InfoRow(Icons.Default.Group, "Broj učesnika: 2–4")
                InfoRow(Icons.Default.LocationOn, "PMF čitaonica")

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Tagovi",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text("PMF") })
                    AssistChip(onClick = {}, label = { Text("Učenje") })
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Meeting ID: $meetingId",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 👇 DUGME NA DNU
            Button(
                onClick = onJoinClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pridruži se sastanku")
            }
        }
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
