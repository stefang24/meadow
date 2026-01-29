package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Views.EditMeetingViewModel
import rs.kg.pmf.bs4s.meadow.Views.EditMeetingViewModelFactory
import rs.kg.pmf.bs4s.meadow.models.UpdateMeetingRequest
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ✅ ADD this helper function:
private fun isTimeInPast(timeString: String): Boolean {
    return try {
        val time = java.time.LocalTime.parse(timeString)
        val now = java.time.LocalTime.now()
        time.isBefore(now)
    } catch (e: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditMeetingScreen(
    viewModelFactory: EditMeetingViewModelFactory,
    onSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: EditMeetingViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState
    val meeting by viewModel.meeting
    val updateSuccess by viewModel.updateSuccess

    var title by remember { mutableStateOf(meeting?.title ?: "") }
    var preferredGender by remember { mutableStateOf(meeting?.preferredGender ?: 0) }
    var isOnline by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var onlineLink by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<Long>()) }

    // Get current date for validation
    val today = remember { LocalDate.now() }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = Instant.ofEpochMilli(utcTimeMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                return !date.isBefore(today)
            }
        }
    )
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    var startTime by remember { mutableStateOf("10:00") }
    var endTime by remember { mutableStateOf("12:00") }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var participantsCount by remember { mutableStateOf(meeting?.participantsCount ?: 4) }


    // Populate fields when meeting loads
    LaunchedEffect(meeting) {
        meeting?.let { m ->
            title = m.title
            preferredGender = m.preferredGender ?: 0
            isOnline = m.isOnline
            location = m.location ?: ""
            onlineLink = m.onlineMeetingLink ?: ""
            selectedInterests = m.interests.map { it.id }.toSet()

            // Parse date
            try {
                selectedDate = LocalDate.parse(m.meetingDate.take(10))
            } catch (e: Exception) {
                selectedDate = LocalDate.now()
            }

            // Parse times
            startTime = m.startTime.take(5)
            endTime = m.endTime.take(5)
        }
    }

    // Navigate back on success
    LaunchedEffect(updateSuccess) {
        if (updateSuccess) {
            onSuccess()
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = Instant.ofEpochMilli(it)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Otkaži") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Pickers
    if (showStartTimePicker) {
        TimePickerDialog(
            onDismiss = { showStartTimePicker = false },
            onConfirm = { hour, minute ->
                startTime = "%02d:%02d".format(hour, minute)
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        TimePickerDialog(
            onDismiss = { showEndTimePicker = false },
            onConfirm = { hour, minute ->
                endTime = "%02d:%02d".format(hour, minute)
                showEndTimePicker = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Izmeni sastanak", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Nazad")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OffWhite
                )
            )
        },
        containerColor = OffWhite
    ) { padding ->

        if (uiState.isLoading && meeting == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PurplePrimary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Naziv sastanka") },
                    placeholder = { Text("npr. Učenje za kolokvijum iz matematike") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedIndicatorColor = PurplePrimary,
                        cursorColor = PurplePrimary
                    )
                )


                // Date & Time
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Datum i vreme", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(12.dp))

                        OutlinedCard(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.DateRange, null, tint = PurplePrimary)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    selectedDate?.format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))
                                        ?: "Izaberi datum"
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TimeCard("Od", startTime, Modifier.weight(1f)) {
                                showStartTimePicker = true
                            }
                            TimeCard("Do", endTime, Modifier.weight(1f)) {
                                showEndTimePicker = true
                            }
                        }
                    }
                }




                // Preferred Gender (optional filter)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Preferirani pol (opcionalno)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = preferredGender == 0,
                                onClick = { preferredGender = 0 },
                                label = { Text("Bilo koji") },
                                leadingIcon = if (preferredGender == 0) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                            FilterChip(
                                selected = preferredGender == 1,
                                onClick = { preferredGender = 1 },
                                label = { Text("Muški") },
                                leadingIcon = if (preferredGender == 1) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                            FilterChip(
                                selected = preferredGender == 2,
                                onClick = { preferredGender = 2 },
                                label = { Text("Ženski") },
                                leadingIcon = if (preferredGender == 2) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Interests
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Interesovanja", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(12.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.interests.forEach { interest ->
                                val isSelected = selectedInterests.contains(interest.id)
                                val bgColor = if (isSelected) {
                                    if (interest.category == InterestTagColors.ACADEMIC_CATEGORY)
                                        YellowAccent
                                    else
                                        PurplePrimary
                                } else {
                                    Color.LightGray
                                }
                                val textColor = if (isSelected) {
                                    if (interest.category == InterestTagColors.ACADEMIC_CATEGORY)
                                        Black
                                    else
                                        Color.White
                                } else {
                                    Color.Gray
                                }

                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedInterests =
                                            if (isSelected) selectedInterests - interest.id
                                            else selectedInterests + interest.id
                                    },
                                    label = { Text(interest.name, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = bgColor,
                                        selectedLabelColor = textColor
                                    )
                                )
                            }
                        }
                    }
                }

                // Location
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Lokacija", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isOnline,
                                onClick = { isOnline = false },
                                label = { Text("Uživo") },
                                leadingIcon = {
                                    Icon(Icons.Default.LocationOn, null, Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                            FilterChip(
                                selected = isOnline,
                                onClick = { isOnline = true },
                                label = { Text("Online") },
                                leadingIcon = {
                                    Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (isOnline) {
                            OutlinedTextField(
                                value = onlineLink,
                                onValueChange = {
                                    onlineLink = it
                                    validationError = null
                                },
                                label = { Text("Link (Zoom/Teams/Meet)") },
                                placeholder = { Text("https://zoom.us/j/...") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(
                                    unfocusedContainerColor = OffWhite,
                                    focusedContainerColor = OffWhite,
                                    focusedIndicatorColor = PurplePrimary
                                )
                            )
                        } else {
                            OutlinedTextField(
                                value = location,
                                onValueChange = {
                                    location = it
                                    validationError = null
                                },
                                label = { Text("Lokacija") },
                                placeholder = { Text("PMF čitaonica, Kafić Centar...") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(
                                    unfocusedContainerColor = OffWhite,
                                    focusedContainerColor = OffWhite,
                                    focusedIndicatorColor = PurplePrimary
                                )
                            )
                        }
                    }
                }

                // Update Button
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !uiState.isLoading,
                    onClick = {
                        validationError = when {
                            title.isBlank() -> "Unesite naziv"
                            selectedDate == null -> "Izaberite datum"
                            selectedDate!!.isBefore(today) -> "Datum ne može biti u prošlosti"
                            // ✅ ADDED: Check if meeting datetime is in the past
                            selectedDate == today && isTimeInPast(startTime) ->
                                "Vreme ne može biti u prošlosti"
                            startTime >= endTime -> "Vreme početka ne može biti posle vremena kraja"
                            !isOnline && location.isBlank() -> "Unesite lokaciju"
                            isOnline && onlineLink.isBlank() -> "Unesite link"
                            else -> null
                        }

                        if (validationError == null) {
                            viewModel.updateMeeting(
                                UpdateMeetingRequest(
                                    title = title,
                                    preferredGender = if (preferredGender == 0) null else preferredGender,
                                    participantsCount = participantsCount,
                                    meetingDate = selectedDate.toString(),
                                    startTime = "$startTime:00",
                                    endTime = "$endTime:00",
                                    isOnline = isOnline,
                                    location = if (isOnline) null else location,
                                    onlineMeetingLink = if (isOnline) onlineLink else null,
                                    interestIds = selectedInterests.toList()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurplePrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Default.Save, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sačuvaj izmene", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Error messages
                validationError?.let { ErrorCard(it) }
                uiState.error?.let { ErrorCard(it) }
            }
        }
    }
}

@Composable
private fun TimeCard(label: String, time: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.outlinedCardColors(containerColor = OffWhite)
    ) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Text(time, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("OK", color = PurplePrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Otkaži")
            }
        },
        text = { TimePicker(state = state) }
    )
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Warning,
                null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                message,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}