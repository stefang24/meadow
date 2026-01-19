package rs.kg.pmf.bs4s.meadow.pages

import rs.kg.pmf.bs4s.meadow.ui.components.DropdownMenuBox
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rs.kg.pmf.bs4s.meadow.Views.EditMeetingViewModel
import rs.kg.pmf.bs4s.meadow.models.UpdateMeetingRequest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMeetingScreen(
    viewModel: EditMeetingViewModel,
    onSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val meeting = viewModel.meeting

    var title by remember { mutableStateOf("") }
    var selectedActivityId by remember { mutableStateOf<Long?>(null) }
    var meetingType by remember { mutableStateOf(0) }
    var preferredGender by remember { mutableStateOf(0) }
    var participants by remember { mutableStateOf(2) }
    var isOnline by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var onlineLink by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<Long>()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Populate fields when meeting loads
    LaunchedEffect(meeting) {
        meeting?.let {
            title = it.title
            selectedActivityId = it.activityTypeId
            meetingType = it.meetingType
            preferredGender = it.preferredGender
            participants = it.participantsCount
            isOnline = it.isOnline
            location = it.location ?: ""
            onlineLink = it.onlineMeetingLink ?: ""
        }
    }

    if (viewModel.updateSuccess) {
        LaunchedEffect(Unit) { onSuccess() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Izmeni sastanak") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Nazad")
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
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Naziv sastanka") },
                    leadingIcon = { Icon(Icons.Default.Event, null) },
                    modifier = Modifier.fillMaxWidth(),
                    isError = validationError != null && title.isBlank()
                )

                Column {
                    Text(
                        "Vrsta aktivnosti",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    DropdownMenuBox(
                        items = viewModel.activityTypes,
                        selectedId = selectedActivityId,
                        onSelected = {
                            selectedActivityId = it
                            validationError = null
                        }
                    )
                }

                Column {
                    Text(
                        "Tip sastanka",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = meetingType == 0,
                            onClick = {
                                meetingType = 0
                                participants = 2
                            },
                            label = { Text("1 na 1") },
                            leadingIcon = if (meetingType == 0) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null
                        )
                        FilterChip(
                            selected = meetingType == 1,
                            onClick = {
                                meetingType = 1
                                if (participants < 3) participants = 4
                            },
                            label = { Text("Mala grupa") },
                            leadingIcon = if (meetingType == 1) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                }

                if (meetingType == 1) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Broj učesnika: $participants",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(
                                    onClick = { if (participants > 3) participants-- }
                                ) {
                                    Icon(Icons.Default.Remove, "Smanji")
                                }
                                FilledTonalIconButton(
                                    onClick = { if (participants < 10) participants++ }
                                ) {
                                    Icon(Icons.Default.Add, "Povećaj")
                                }
                            }
                        }
                        Slider(
                            value = participants.toFloat(),
                            onValueChange = { participants = it.toInt() },
                            valueRange = 3f..10f,
                            steps = 6
                        )
                    }
                }

                Column {
                    Text(
                        "Preferirani pol",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sve" to 0, "Muško" to 1, "Žensko" to 2).forEach { (label, value) ->
                            FilterChip(
                                selected = preferredGender == value,
                                onClick = { preferredGender = value },
                                label = { Text(label) },
                                leadingIcon = if (preferredGender == value) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }

                Column {
                    Text(
                        "Interesovanja",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                label = { Text(interest.name) },
                                leadingIcon = if (selectedInterests.contains(interest.id)) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }

                HorizontalDivider()

                Column {
                    Text(
                        "Lokacija",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = isOnline,
                            onCheckedChange = { isOnline = it }
                        )
                        Icon(
                            if (isOnline) Icons.Default.Videocam else Icons.Default.LocationOn,
                            null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (isOnline) "Online sastanak" else "Fizički sastanak",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    if (isOnline) {
                        OutlinedTextField(
                            value = onlineLink,
                            onValueChange = {
                                onlineLink = it
                                validationError = null
                            },
                            label = { Text("Zoom/Teams/Meet link") },
                            leadingIcon = { Icon(Icons.Default.Link, null) },
                            placeholder = { Text("https://zoom.us/j/...") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = validationError != null && isOnline && onlineLink.isBlank()
                        )
                    } else {
                        OutlinedTextField(
                            value = location,
                            onValueChange = {
                                location = it
                                validationError = null
                            },
                            label = { Text("Lokacija") },
                            leadingIcon = { Icon(Icons.Default.Place, null) },
                            placeholder = { Text("PMF čitaonica, Kafić Center...") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = validationError != null && !isOnline && location.isBlank()
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        validationError = when {
                            selectedActivityId == null -> "Izaberite vrstu aktivnosti"
                            title.isBlank() -> "Unesite naziv sastanka"
                            isOnline && onlineLink.isBlank() -> "Unesite link za online sastanak"
                            !isOnline && location.isBlank() -> "Unesite lokaciju"
                            else -> null
                        }

                        if (validationError == null) {
                            viewModel.updateMeeting(
                                UpdateMeetingRequest(
                                    title = title,
                                    activityTypeId = selectedActivityId!!,
                                    meetingType = meetingType,
                                    preferredGender = preferredGender,
                                    participantsCount = if (meetingType == 0) 2 else participants,
                                    startTime = "10:00",
                                    endTime = "14:00",
                                    isOnline = isOnline,
                                    location = if (isOnline) null else location,
                                    onlineMeetingLink = if (isOnline) onlineLink else null,
                                    facultyStudyProgramId = null,
                                    interestIds = selectedInterests.toList()
                                )
                            )
                        }
                    },
                    enabled = !viewModel.isLoading
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Sačuvaj izmene")
                }

                validationError?.let { errorMsg ->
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
                                Icons.Default.Warning,
                                null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                errorMsg,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                viewModel.error?.let { errorMsg ->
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
                            Text(
                                errorMsg,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}