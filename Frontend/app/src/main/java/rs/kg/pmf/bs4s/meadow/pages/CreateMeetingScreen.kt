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
import androidx.compose.ui.unit.dp
import rs.kg.pmf.bs4s.meadow.Views.CreateMeetingViewModel
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest
import rs.kg.pmf.bs4s.meadow.ui.components.DropdownMenuBox
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateMeetingScreen(
    viewModel: CreateMeetingViewModel,
    onSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    // Polja forme
    var title by remember { mutableStateOf("") }
    var selectedActivityId by remember { mutableStateOf<Long?>(null) }
    var meetingType by remember { mutableStateOf(0) } // 0: 1 na 1, 1: Grupa
    var participants by remember { mutableStateOf(3) }
    var preferredGender by remember { mutableStateOf(0) }
    var isOnline by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var onlineLink by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<Long>()) }

    // State-ovi za Datum i Vreme
    val datePickerState = rememberDatePickerState()
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateText by remember { mutableStateOf("Izaberi datum") }

    var startTime by remember { mutableStateOf("10:00") }
    var endTime by remember { mutableStateOf("12:00") }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }

    // Navigacija nakon uspeha
    if (viewModel.createdMeetingId != null) {
        LaunchedEffect(Unit) { onSuccess() }
    }

    // --- DIJALOZI ---
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        val date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                        selectedDateText = date.toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Otkaži") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (showStartTimePicker) {
        TimePickerSelectionDialog(
            onDismiss = { showStartTimePicker = false },
            onConfirm = { state ->
                startTime = String.format("%02d:%02d", state.hour, state.minute)
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        TimePickerSelectionDialog(
            onDismiss = { showEndTimePicker = false },
            onConfirm = { state ->
                endTime = String.format("%02d:%02d", state.hour, state.minute)
                showEndTimePicker = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Novi sastanak") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Nazad") }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. NASLOV
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Šta planiraš?") },
                placeholder = { Text("npr. Kafa i učenje") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            // 2. DATUM
            Column {
                Text("Datum", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                OutlinedCard(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DateRange, null)
                        Spacer(Modifier.width(12.dp))
                        Text(selectedDateText)
                    }
                }
            }

            // 3. VREME
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeCard(label = "Od", time = startTime, modifier = Modifier.weight(1f)) { showStartTimePicker = true }
                TimeCard(label = "Do", time = endTime, modifier = Modifier.weight(1f)) { showEndTimePicker = true }
            }

//            // 4. VRSTA AKTIVNOSTI
//            Column {
//                Text("Kategorija", style = MaterialTheme.typography.labelLarge)
//                Spacer(Modifier.height(8.dp))
//                DropdownMenuBox(
//                    items = viewModel.activityTypes,
//                    selectedId = selectedActivityId,
//                    onSelected = { selectedActivityId = it }
//                )
//            }

            // 5. GRUPA I BROJ OSOBA
            Column {
                Text("Broj ljudi", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = meetingType == 0, onClick = { meetingType = 0 }, label = { Text("1 na 1") })
                    FilterChip(selected = meetingType == 1, onClick = { meetingType = 1 }, label = { Text("Grupa") })
                }
                if (meetingType == 1) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Broj učesnika: $participants")
                            Slider(value = participants.toFloat(), onValueChange = { participants = it.toInt() }, valueRange = 3f..10f, steps = 6)
                        }
                    }
                }
            }

            // 6. INTERESOVANJA (FlowRow - Oblačići)
            Column {
                Text("Interesovanja (Tagovi)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    viewModel.interests.forEach { interest ->
                        FilterChip(
                            selected = selectedInterests.contains(interest.id),
                            onClick = {
                                selectedInterests = if (selectedInterests.contains(interest.id)) selectedInterests - interest.id else selectedInterests + interest.id
                            },
                            label = { Text(interest.name) }
                        )
                    }
                }
            }

            // 7. LOKACIJA (Switch za Online)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    var isOnline by remember { mutableStateOf(false) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isOnline,
                            onClick = { isOnline = false },
                            label = { Text("Uživo 📍") }
                        )
                        FilterChip(
                            selected = isOnline,
                            onClick = { isOnline = true },
                            label = { Text("Online 🎥") }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    if (isOnline) {
                        OutlinedTextField(value = onlineLink, onValueChange = { onlineLink = it }, label = { Text("Link (Zoom/Teams)") }, modifier = Modifier.fillMaxWidth())
                    } else {
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokacija (kafić, sala...)") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // 8. DUGME ZA KRAJ
            Button(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                onClick = {
                    validationError = when {
                        title.isBlank() -> "Unesite naziv"
                        selectedDateText == "Izaberi datum" -> "Izaberite datum"
                        selectedActivityId == null -> "Izaberite kategoriju"
                        !isOnline && location.isBlank() -> "Unesite lokaciju"
                        else -> null
                    }

                    if (validationError == null) {
                        viewModel.createMeeting(
                            CreateMeetingRequest(
                                title = title,
                                activityTypeId = selectedActivityId!!,
                                meetingType = meetingType,
                                preferredGender = preferredGender,
                                participantsCount = if (meetingType == 0) 2 else participants,
                                startTime = "${selectedDateText}T${startTime}:00",
                                endTime = "${selectedDateText}T${endTime}:00",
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
                if (viewModel.isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                else Text("Objavi Sastanak")
            }

            // Prikaz grešaka
            validationError?.let { ErrorCard(it) }
            viewModel.error?.let { ErrorCard(it) }
        }
    }
}

@Composable
fun TimeCard(label: String, time: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(time, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerSelectionDialog(onDismiss: () -> Unit, onConfirm: (TimePickerState) -> Unit) {
    val state = rememberTimePickerState()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(state) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Otkaži") } },
        text = { TimePicker(state = state) }
    )
}

@Composable
fun ErrorCard(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text(message, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}