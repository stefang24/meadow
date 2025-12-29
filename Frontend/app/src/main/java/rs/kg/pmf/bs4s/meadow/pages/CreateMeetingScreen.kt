package rs.kg.pmf.bs4s.meadow.pages

import rs.kg.pmf.bs4s.meadow.ui.components.DropdownMenuBox
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rs.kg.pmf.bs4s.meadow.Views.CreateMeetingViewModel
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest

@Composable
fun CreateMeetingScreen(
    viewModel: CreateMeetingViewModel,
    onSuccess: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedActivityId by remember { mutableStateOf<Long?>(null) }
    var meetingType by remember { mutableStateOf(0) }
    var preferredGender by remember { mutableStateOf(0) }
    var participants by remember { mutableStateOf(2) }
    var isOnline by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<Long>()) }

    if (viewModel.createdMeetingId != null) {
        onSuccess()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text("Kreiraj sastanak", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Naziv sastanka") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        // ===== Activity Type =====
        Text("Vrsta aktivnosti")
            DropdownMenuBox(
            items = viewModel.activityTypes,
            selectedId = selectedActivityId,
            onSelected = { selectedActivityId = it }
        )

        Spacer(Modifier.height(12.dp))

        // ===== Meeting type =====
        Text("Broj učesnika")
        Row {
            FilterChip(
                selected = meetingType == 0,
                onClick = { meetingType = 0 },
                label = { Text("1 na 1") }
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = meetingType == 1,
                onClick = { meetingType = 1 },
                label = { Text("Mala grupa") }
            )
        }

        Spacer(Modifier.height(12.dp))

        // ===== Gender =====
        Text("Preferirani pol")
        Row {
            listOf("Sve", "Muško", "Žensko").forEachIndexed { index, label ->
                FilterChip(
                    selected = preferredGender == index,
                    onClick = { preferredGender = index },
                    label = { Text(label) }
                )
                Spacer(Modifier.width(6.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        // ===== Interests =====
        Text("Interesovanja")
        LazyRow {
            items(viewModel.interests) { interest ->
                FilterChip(
                    selected = selectedInterests.contains(interest.id),
                    onClick = {
                        selectedInterests =
                            if (selectedInterests.contains(interest.id))
                                selectedInterests - interest.id
                            else
                                selectedInterests + interest.id
                    },
                    label = { Text(interest.name) }
                )
                Spacer(Modifier.width(6.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        // ===== Online =====
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = isOnline,
                onCheckedChange = { isOnline = it }
            )
            Text("Online sastanak")
        }

        if (!isOnline) {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Lokacija") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.createMeeting(
                    CreateMeetingRequest(
                        title = title,
                        activityTypeId = selectedActivityId ?: return@Button,
                        meetingType = meetingType,
                        preferredGender = preferredGender,
                        participantsCount = participants,
                        startTime = "10:00",
                        endTime = "14:00",
                        isOnline = isOnline,
                        location = if (isOnline) null else location,
                        facultyStudyProgramId = null,
                        interestIds = selectedInterests.toList()
                    )
                )
            }
        ) {
            Text("Kreiraj otvoren sastanak")
        }

        viewModel.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}
