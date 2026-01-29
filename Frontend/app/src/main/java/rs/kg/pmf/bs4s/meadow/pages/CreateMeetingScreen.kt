package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Views.CreateMeetingViewModel
import rs.kg.pmf.bs4s.meadow.Views.CreateMeetingViewModelFactory
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest
import rs.kg.pmf.bs4s.meadow.models.MatchedUserDto
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun getImageUrl(picture: String?): String? {
    if (picture.isNullOrBlank()) return null
    return if (picture.startsWith("http://") || picture.startsWith("https://")) {
        picture
    } else {
        "$BASE_IMAGE_URL$picture"
    }
}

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
fun CreateMeetingScreen(
    viewModelFactory: CreateMeetingViewModelFactory,
    onSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: CreateMeetingViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState

    var title by remember { mutableStateOf("") }
    var meetingFormat by remember { mutableStateOf(1) } // 0 = 1-on-1, 1 = Group
    var participantsCount by remember { mutableStateOf(4) }
    var preferredGender by remember { mutableStateOf(0) } // 0 = Any, 1 = Male, 2 = Female
    var isOnline by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var onlineLink by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<Long>()) }
    var meetingVisibility by remember { mutableStateOf("Public") }
    var selectedInvitees by remember { mutableStateOf(setOf<Long>()) }
    var showUserPicker by remember { mutableStateOf(false) }
    var userSearchQuery by remember { mutableStateOf("") }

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

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Navigate back on success
    LaunchedEffect(uiState.createdMeetingId) {
        if (uiState.createdMeetingId != null) {
            viewModel.clearCreatedId()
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
                }) { Text("OK", color = PurplePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Otkaži") }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = PurplePrimary,
                    todayDateBorderColor = PurplePrimary
                )
            )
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

    // User Picker Dialog with Search
    if (showUserPicker) {
        UserPickerDialogWithSearch(
            matchedUsers = uiState.matchedUsers,
            selectedUserIds = selectedInvitees,
            isLoading = uiState.loadingMatches,
            searchQuery = userSearchQuery,
            onSearchQueryChange = { userSearchQuery = it },
            onUserToggle = { userId ->
                selectedInvitees = if (selectedInvitees.contains(userId)) {
                    selectedInvitees - userId
                } else {
                    selectedInvitees + userId
                }
            },
            onDismiss = {
                showUserPicker = false
                userSearchQuery = ""
            },
            onConfirm = {
                showUserPicker = false
                userSearchQuery = ""
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Novi sastanak", fontWeight = FontWeight.Bold) },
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding() // Important: adds padding when keyboard is shown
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
                    viewModel.clearError()
                },
                label = { Text("Šta planiraš?") },
                placeholder = { Text("npr. Učenje za kolokvijum iz matematike") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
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

            // Meeting Format
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, Black, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tip sastanka", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = meetingFormat == 0,
                            onClick = {
                                meetingFormat = 0
                                participantsCount = 2
                                meetingVisibility = "Private"
                            },
                            label = { Text("1 na 1") },
                            leadingIcon = if (meetingFormat == 0) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = meetingFormat == 1,
                            onClick = {
                                meetingFormat = 1
                                if (participantsCount < 3) participantsCount = 4
                            },
                            label = { Text("Grupa") },
                            leadingIcon = if (meetingFormat == 1) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    if (meetingFormat == 1) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Broj učesnika: $participantsCount",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                        Slider(
                            value = participantsCount.toFloat(),
                            onValueChange = { participantsCount = it.toInt() },
                            valueRange = 3f..10f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = PurplePrimary,
                                activeTrackColor = PurplePrimary
                            )
                        )
                    }
                }
            }

            // Gender Preference (NEW)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, Black, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Preferencija pola (opciono)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = preferredGender == 0,
                            onClick = { preferredGender = 0 },
                            label = { Text("Svejedno") },
                            leadingIcon = if (preferredGender == 0) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = preferredGender == 1,
                            onClick = { preferredGender = 1 },
                            label = { Text("Muški") },
                            leadingIcon = if (preferredGender == 1) {
                                { Icon(Icons.Default.Man, null, Modifier.size(18.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = preferredGender == 2,
                            onClick = { preferredGender = 2 },
                            label = { Text("Ženski") },
                            leadingIcon = if (preferredGender == 2) {
                                { Icon(Icons.Default.Woman, null, Modifier.size(18.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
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

            // Visibility and Invites - UPDATED to include 1-on-1
            if (meetingFormat == 1 || (meetingFormat == 0 && meetingVisibility == "Private")) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Black, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Only show visibility toggle for group meetings
                        if (meetingFormat == 1) {
                            Text("Vidljivost", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(12.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = meetingVisibility == "Public",
                                    onClick = { meetingVisibility = "Public" },
                                    label = { Text("Javno") },
                                    leadingIcon = if (meetingVisibility == "Public") {
                                        { Icon(Icons.Default.Public, null, Modifier.size(18.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PurplePrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                                FilterChip(
                                    selected = meetingVisibility == "Private",
                                    onClick = { meetingVisibility = "Private" },
                                    label = { Text("Privatno") },
                                    leadingIcon = if (meetingVisibility == "Private") {
                                        { Icon(Icons.Default.Lock, null, Modifier.size(18.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PurplePrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        } else {
                            // For 1-on-1, just show title
                            Text("Pozivnice", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        // Show invite button for private meetings (both group and 1-on-1)
                        if (meetingVisibility == "Private") {
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    // Search for matched users before showing picker
                                    val request = buildMeetingRequest(
                                        title, meetingFormat, participantsCount, preferredGender,
                                        selectedDate, startTime, endTime, isOnline, location,
                                        onlineLink, selectedInterests, meetingVisibility, emptyList()
                                    )
                                    viewModel.getMatchedUsers(request)
                                    showUserPicker = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurpleSecondary,
                                    contentColor = Black
                                )
                            ) {
                                Icon(Icons.Default.PersonSearch, null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (meetingFormat == 0)
                                        "Pozovi korisnika (${selectedInvitees.size})"
                                    else
                                        "Pozovi korisnike (${selectedInvitees.size})"
                                )
                            }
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
                                viewModel.clearError()
                            },
                            label = { Text("Link (Zoom/Teams/Meet)") },
                            placeholder = { Text("https://zoom.us/j/...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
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
                                viewModel.clearError()
                            },
                            label = { Text("Lokacija") },
                            placeholder = { Text("PMF čitaonica, Kafić Centar...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                unfocusedContainerColor = OffWhite,
                                focusedContainerColor = OffWhite,
                                focusedIndicatorColor = PurplePrimary
                            )
                        )
                    }
                }
            }

            // Add some space before the button to ensure it's visible with keyboard
            Spacer(Modifier.height(8.dp))

            // Create Button
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !uiState.isLoading,
                onClick = {
                    // Hide keyboard before validation
                    keyboardController?.hide()
                    focusManager.clearFocus()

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
                        selectedInterests.isEmpty() -> "Izaberite bar jedno interesovanje"
                        meetingVisibility == "Private" && selectedInvitees.isEmpty() -> {
                            if (meetingFormat == 0)
                                "Pozovite korisnika za privatni sastanak 1-na-1"
                            else
                                "Pozovite bar jednog korisnika za privatni sastanak"
                        }
                        else -> null
                    }

                    if (validationError == null) {
                        val request = buildMeetingRequest(
                            title, meetingFormat, participantsCount, preferredGender,
                            selectedDate, startTime, endTime, isOnline, location,
                            onlineLink, selectedInterests, meetingVisibility,
                            selectedInvitees.toList()
                        )
                        viewModel.createMeeting(request)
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
                    Icon(Icons.Default.CheckCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Objavi sastanak", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Error messages
            validationError?.let { ErrorCard(it) }
            uiState.error?.let { ErrorCard(it) }

            // Extra padding at bottom for keyboard
            Spacer(Modifier.height(100.dp))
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
private fun UserPickerDialogWithSearch(
    matchedUsers: List<MatchedUserDto>,
    selectedUserIds: Set<Long>,
    isLoading: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onUserToggle: (Long) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Filter users based on search query
    val filteredUsers = remember(matchedUsers, searchQuery) {
        if (searchQuery.isBlank()) {
            matchedUsers
        } else {
            matchedUsers.filter { user ->
                val fullName = "${user.firstName} ${user.lastName}".lowercase()
                fullName.contains(searchQuery.lowercase())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Potvrdi (${selectedUserIds.size})", color = PurplePrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Otkaži")
            }
        },
        title = { Text("Pozovi korisnike") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Pretraži po imenu...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, null, tint = PurplePrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, null)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    ),
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = OffWhite,
                        focusedContainerColor = OffWhite,
                        focusedIndicatorColor = PurplePrimary,
                        cursorColor = PurplePrimary
                    )
                )

                // User List
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PurplePrimary)
                    }
                } else if (filteredUsers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.PersonOff,
                                null,
                                tint = Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (searchQuery.isBlank())
                                    "Nema pronađenih korisnika"
                                else
                                    "Nema rezultata za \"$searchQuery\"",
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pokušaj da uneseš naslov i izabereš interese",
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredUsers) { user ->
                            UserPickerItem(
                                user = user,
                                isSelected = selectedUserIds.contains(user.userId),
                                onToggle = { onUserToggle(user.userId) }
                            )
                        }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun UserPickerItem(
    user: MatchedUserDto,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) PurpleSecondary else Color.White
        ),
        border = if (isSelected) null else CardDefaults.outlinedCardBorder(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // ✅ FIXED: Added ContentScale.Crop to fill the image properly
                AsyncImage(
                    model = getImageUrl(user.picture),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SoftPurple)
                )
                Column {
                    Text(
                        "${user.firstName} ${user.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "${user.commonInterestCount} zajednička interesovanja",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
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

private fun buildMeetingRequest(
    title: String,
    meetingFormat: Int,
    participantsCount: Int,
    preferredGender: Int,
    selectedDate: LocalDate?,
    startTime: String,
    endTime: String,
    isOnline: Boolean,
    location: String,
    onlineLink: String,
    selectedInterests: Set<Long>,
    meetingVisibility: String,
    invitedUserIds: List<Long>
): CreateMeetingRequest {
    return CreateMeetingRequest(
        title = title,
        meetingVisibility = meetingVisibility,
        meetingFormat = meetingFormat,
        preferredGender = if (preferredGender == 0) null else preferredGender,
        participantsCount = if (meetingFormat == 0) 2 else participantsCount,
        meetingDate = selectedDate?.toString() ?: LocalDate.now().toString(),
        startTime = "$startTime:00",
        endTime = "$endTime:00",
        isOnline = isOnline,
        location = if (isOnline) null else location,
        onlineMeetingLink = if (isOnline) onlineLink else null,
        facultyStudyProgramId = null,
        interestIds = selectedInterests.toList(),
        invitedUserIds = if (invitedUserIds.isEmpty()) null else invitedUserIds
    )
}