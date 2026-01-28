package rs.kg.pmf.bs4s.meadow.pages

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import rs.kg.pmf.bs4s.meadow.components.InterestChip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.compose.rememberImagePainter
import rs.kg.pmf.bs4s.meadow.Views.ApiViewModel
import rs.kg.pmf.bs4s.meadow.models.Faculty
import rs.kg.pmf.bs4s.meadow.models.StudyProgram
import rs.kg.pmf.bs4s.meadow.models.University
import rs.kg.pmf.bs4s.meadow.ApiViewModelFactory
import rs.kg.pmf.bs4s.meadow.common.FacultySaver
import rs.kg.pmf.bs4s.meadow.common.StudyProgramSaver
import rs.kg.pmf.bs4s.meadow.common.UniversitySaver
import rs.kg.pmf.bs4s.meadow.models.ChangePasswordDto
import rs.kg.pmf.bs4s.meadow.models.ChangePasswordResponse
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import kotlin.math.log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModelFactory
import rs.kg.pmf.bs4s.meadow.components.BlockUserDialog
import rs.kg.pmf.bs4s.meadow.components.MeetingInviteDialog
import rs.kg.pmf.bs4s.meadow.components.ReportUserDialog
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.models.InviteUsersRequest
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.VisualTransformation

// Helper function to validate password requirements
// Regex: 8-20 karaktera, obavezno jedno veliko slovo, obavezni brojevi
private fun validatePasswordRequirements(password: String): String? {
    val passwordRegex = "^(?=.*[A-Z])(?=.*\\d)[A-Za-z\\d]{8,20}$".toRegex()

    return when {
        password.isEmpty() -> "Šifra je obavezna"
        password.length < 8 -> "Šifra mora imati najmanje 8 karaktera"
        password.length > 20 -> "Šifra može imati najviše 20 karaktera"
        !password.contains(Regex("[A-Z]")) -> "Šifra mora sadržati najmanje jedno veliko slovo"
        !password.contains(Regex("\\d")) -> "Šifra mora sadržati najmanje jedan broj"
        !passwordRegex.matches(password) -> "Šifra sadrži nedozvoljene karaktere"
        else -> null
    }
}

// Helper function to check if meeting has passed
private fun isPastMeeting(meetingDate: String, startTime: String): Boolean {
    return try {
        val date = java.time.LocalDate.parse(meetingDate.take(10))
        val time = java.time.LocalTime.parse(startTime.take(5))
        val meetingDateTime = java.time.LocalDateTime.of(date, time)
        meetingDateTime.isBefore(java.time.LocalDateTime.now())
    } catch (e: Exception) {
        false
    }
}

// Helper function to check if user is already invited
private fun isUserAlreadyInvited(meeting: rs.kg.pmf.bs4s.meadow.models.MeetingResponse, userId: Long): Boolean {
    // Check if user is already a participant
    if (meeting.participants.any { it.userId == userId }) {
        return true
    }
    // Note: We can't check invitations here without the backend data
    // This will be handled in the next fix
    return false
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, id: Long, onInterestsClick: () -> Unit, onChatClick: () -> Unit, viewModel: ApiViewModel = viewModel(factory = ApiViewModelFactory), logOutNav: NavController? = null) {


    val context = LocalContext.current

    val prefsManager = remember { SharedPreferencesManager(context) }
    val currentUserId = prefsManager.getUserId()

    var isBlocked by remember { mutableStateOf(false) }
    var iBlockedThem by remember { mutableStateOf(false) }
    var theyBlockedMe by remember { mutableStateOf(false) }
    var blockCheckLoading by remember { mutableStateOf(true) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var inviteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(key1 = Unit) {
        viewModel.fetchUserProfile(id)

        if (id != currentUserId) {
            blockCheckLoading = true
            try {
                val response = RetrofitClient.securityService.isBlocked(id)
                if (response.isSuccessful) {
                    val body = response.body()
                    iBlockedThem = body?.get("iBlockedThem") as? Boolean ?: false
                    theyBlockedMe = body?.get("theyBlockedMe") as? Boolean ?: false
                    isBlocked = iBlockedThem || theyBlockedMe
                    Log.d("ProfileScreen", "Block status: iBlockedThem=$iBlockedThem, theyBlockedMe=$theyBlockedMe")
                }
            } catch (e: Exception) {
                Log.e("ProfileScreen", "Error checking block status", e)
            } finally {
                blockCheckLoading = false
            }
        } else {
            blockCheckLoading = false
        }

    }

    var showAfterMessage by remember { mutableStateOf(false) }

    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }

    val userProfile by viewModel.userProfile.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingDetails by viewModel.isLoadingDetails.collectAsState()

    var isEditing by rememberSaveable { mutableStateOf(false) }
    var isPassword by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var editedFirstName by rememberSaveable { mutableStateOf("") }
    var editedLastName by rememberSaveable { mutableStateOf("") }
    var editedGender by rememberSaveable { mutableStateOf("") }
    var editedCity by rememberSaveable { mutableStateOf("") }
    var editedStudyLevel by rememberSaveable { mutableStateOf("") }

    // Error states for name validation
    var firstNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var lastNameError by rememberSaveable { mutableStateOf<String?>(null) }


    val isUploadingImage by viewModel.isUploadingImage.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()

    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    // Password validation states
    var currentPasswordError by rememberSaveable { mutableStateOf<String?>(null) }
    var newPasswordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmPasswordError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordChangeSuccess by rememberSaveable { mutableStateOf(false) }
    var passwordChangeError by rememberSaveable { mutableStateOf<String?>(null) }
    var isChangingPassword by rememberSaveable { mutableStateOf(false) }

    val allUniversities = viewModel.universities.collectAsState().value // List<University>
    val allFaculties = viewModel.faculties.collectAsState().value // List<Faculty>
    val allPrograms = viewModel.programs.collectAsState().value // List<Program>
    val allFacultyPrograms = viewModel.facultyPrograms.collectAsState().value
    val allInterests = viewModel.interests.collectAsState().value

    var selectedUniversity by rememberSaveable(stateSaver = UniversitySaver) { mutableStateOf<University?>(null) }
    var selectedFaculty by rememberSaveable(stateSaver = FacultySaver) { mutableStateOf<Faculty?>(null) }
    var selectedProgram by rememberSaveable(stateSaver = StudyProgramSaver) { mutableStateOf<StudyProgram?>(null) }

    var isUniExpanded by remember { mutableStateOf(false) }
    var isFacultyExpanded by remember { mutableStateOf(false) }
    var isProgramExpanded by remember { mutableStateOf(false) }
    var isGenderExpanded by remember { mutableStateOf(false) }
    var isCityExpanded by remember { mutableStateOf(false) }
    var isStudyLevelExpanded by remember { mutableStateOf(false) }

    // Liste za dropdown menije
    val cities = listOf("Beograd", "Novi Sad", "Kragujevac", "Niš", "Subotica")
    val studyLevels = listOf(
        "OAS1", "OAS2", "OAS3", "OAS4", "OAS5", "OAS6",
        "MAS1", "MAS2",
        "DAS1", "DAS2", "DAS3"
    )
    val genders = listOf("Muški", "Ženski", "Ne želim da navedem")

    var profileImageUrl by rememberSaveable { mutableStateOf(userProfile?.picture) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var originalImageUrl by remember { mutableStateOf<String?>(null) } // ✅ Store original URL
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }
    val cameraImageUri = remember { mutableStateOf<Uri?>(null) }

    fun createImageFile(context: Context): Uri {
        val timeStamp = System.currentTimeMillis()
        val imageFile = File(context.cacheDir, "profile_camera_${timeStamp}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            selectedImageUri = cameraImageUri.value
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = createImageFile(context)
            cameraImageUri.value = uri
            cameraLauncher.launch(uri)
        } else {
            showPermissionDeniedDialog = true
        }
    }

    fun launchCamera() {
        val permission = Manifest.permission.CAMERA
        when {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> {
                val uri = createImageFile(context)
                cameraImageUri.value = uri
                cameraLauncher.launch(uri)
            }
            else -> {
                cameraPermissionLauncher.launch(permission)
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(userProfile?.picture) {
        if (userProfile?.picture != null) {
            val fullUrl = BASE_IMAGE_URL + userProfile!!.picture
            profileImageUrl = fullUrl
            // ✅ Store original URL when profile loads
            if (originalImageUrl == null) {
                originalImageUrl = fullUrl
            }
        }
    }

    // ✅ ADDED: State for available meetings
    var availableMeetings by remember { mutableStateOf<List<MeetingResponse>>(emptyList()) }
    var isLoadingAvailableMeetings by remember { mutableStateOf(false) }

    // ✅ ADDED: Load available meetings when dialog opens
    LaunchedEffect(showInviteDialog) {
        if (showInviteDialog && id != currentUserId) {
            isLoadingAvailableMeetings = true
            try {
                val response = RetrofitClient.meetingsApi.getMeetingsAvailableForInvite(id)
                if (response.isSuccessful && response.body() != null) {
                    availableMeetings = response.body()!!
                }
            } catch (e: Exception) {
                Log.e("ProfileScreen", "Error loading available meetings", e)
                inviteError = "Greška pri učitavanju sastanaka"
            } finally {
                isLoadingAvailableMeetings = false
            }
        }
    }
    LaunchedEffect(isUploadingImage) {
        if (!isUploadingImage && uploadError == null && selectedImageUri != null) {
            // Upload successful - clear selection and update original
            delay(500) // Small delay to ensure backend has processed
            viewModel.fetchUserProfile(id) // Refresh profile to get new image URL
            selectedImageUri = null
            originalImageUrl = profileImageUrl
        }
    }

// ✅ ADD: Watch for upload error to restore original image
    LaunchedEffect(uploadError) {
        if (uploadError != null && originalImageUrl != null) {
            // ✅ Restore original image on error
            profileImageUrl = originalImageUrl
            selectedImageUri = null
        }
    }


    val filteredFaculties = allFaculties.filter { faculty ->
        faculty.universityId == selectedUniversity?.id
    }

    val filteredPrograms = allFacultyPrograms.filter { program ->
        program.facultyId == selectedFaculty?.id
    }

    var usersInterest: List<String> = emptyList()



    fun updateProfile() {
        // Validacija minimalne dužine imena i prezimena
        val trimmedFirstName = editedFirstName.trim()
        val trimmedLastName = editedLastName.trim()

        if (trimmedFirstName.length < 3 || trimmedLastName.length < 3) {
            return // Ne dozvoli čuvanje ako ime ili prezime ima manje od 3 slova
        }

        if(selectedUniversity == null || selectedFaculty == null || selectedProgram == null)
        {
            return;
        }

        // Kapitalizuj prvo slovo imena i prezimena
        val capitalizedFirstName = trimmedFirstName.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
        val capitalizedLastName = trimmedLastName.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }

        userProfile!!.facultyStudyProgramId = filteredPrograms.find { program ->
            program.facultyId == selectedFaculty!!.id && program.studyProgramId == selectedProgram!!.id
        }!!.id
        userProfile!!.universityName = selectedUniversity!!.name;
        userProfile!!.facultyName = selectedFaculty!!.name;
        userProfile!!.programName = selectedProgram!!.name;
        userProfile!!.firstName = capitalizedFirstName;
        userProfile!!.lastName = capitalizedLastName;
        userProfile!!.gender = editedGender
        userProfile!!.city = editedCity
        userProfile!!.studyLevel = editedStudyLevel
        viewModel.updateProfile(userProfile!!);

        // Reset error states after successful update
        firstNameError = null
        lastNameError = null

        isEditing = !isEditing;
    }

    var showUnblockDialog by remember { mutableStateOf(false) }

    if (isBlocked && !blockCheckLoading) {
        BlockedProfileScreen(
            userName = userProfile?.let { "${it.firstName} ${it.lastName}" } ?: "User",
            iBlockedThem = iBlockedThem,
            theyBlockedMe = theyBlockedMe,
            onUnblock = {
                showUnblockDialog = true
            },
            onBack = {
                navController.popBackStack()
            }
        )

        // ✅ UNBLOCK DIALOG
        if (showUnblockDialog) {
            AlertDialog(
                onDismissRequest = { showUnblockDialog = false },
                title = { Text("Odblokiraj korisnika") },
                text = { Text("Da li si siguran da želiš da odblokiraš ovog korisnika?") },
                confirmButton = {
                    Button(
                        onClick = {
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                try {
                                    val response = RetrofitClient.securityService.unblockUser(
                                        mapOf("userIdToUnblock" to id)
                                    )
                                    if (response.isSuccessful) {
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            isBlocked = false
                                            iBlockedThem = false
                                            showUnblockDialog = false
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.e("ProfileScreen", "Error unblocking user", e)
                                }
                            }
                        }
                    ) {
                        Text("Odblokiraj")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUnblockDialog = false }) {
                        Text("Otkaži")
                    }
                }
            )
        }

        return
    }

    if (showInviteDialog) {
        val userProfile = viewModel.userProfile.collectAsState().value
        val coroutineScope = rememberCoroutineScope()

        MeetingInviteDialog(
            userId = id,
            userName = "${userProfile?.firstName ?: ""} ${userProfile?.lastName ?: ""}".trim(),
            userPicture = userProfile?.picture,
            meetings = availableMeetings, // ✅ CHANGED: Use filtered list
            isLoading = isLoadingAvailableMeetings, // ✅ CHANGED: Use loading state
            error = inviteError,
            onDismiss = {
                showInviteDialog = false
                inviteError = null
                availableMeetings = emptyList() // ✅ ADDED: Clear list
            },
            onInviteToMeeting = { meetingId ->
                coroutineScope.launch {
                    try {
                        val response = RetrofitClient.meetingsApi.inviteUsers(
                            meetingId,
                            InviteUsersRequest(listOf(id))
                        )
                        if (response.isSuccessful) {
                            showInviteDialog = false
                            inviteError = null
                            availableMeetings = emptyList()
                            // TODO: Show success toast/snackbar
                        } else {
                            inviteError = "Greška pri slanju pozivnice"
                        }
                    } catch (e: Exception) {
                        inviteError = e.message ?: "Greška"
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                if(id == prefsManager.getUserId())
                {
                    Text("Moj Profil")
                }

                else
                    Text("Profil")            },
                actions = {
                    if(id == prefsManager.getUserId())
                    {
                        IconButton(
                            onClick ={ navController.navigate(Routes.BlockedUsers)}
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = "Block",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if(prefsManager.getUserRole() == "Admin")
                        {
                            IconButton(
                                onClick = { navController.navigate(Routes.AdminDashboard)}
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = onChatClick
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "Chat",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                },
                navigationIcon = {
                    if(id != prefsManager.getUserId())
                    {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.Black
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 120.dp)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }

        } else if(userProfile != null && !isPassword && !isLoadingDetails){

            LaunchedEffect(userProfile) {
                editedFirstName = userProfile!!.firstName
                editedLastName = userProfile!!.lastName
                editedGender = userProfile!!.gender
                editedCity = userProfile!!.city
                editedStudyLevel = userProfile!!.studyLevel
                profileImageUrl = if (userProfile!!.picture?.startsWith("http") == true) {
                    userProfile!!.picture
                } else {
                    BASE_IMAGE_URL + userProfile!!.picture
                }
                //profileImageUrl = BASE_IMAGE_URL + userProfile!!.picture
                selectedUniversity = allUniversities.find { university -> university.name == userProfile!!.universityName }
                selectedFaculty = allFaculties.find { faculty -> faculty.name == userProfile!!.facultyName }
                selectedProgram = allPrograms.find { program -> program.name == userProfile!!.programName }

                // Reset error states
                firstNameError = null
                lastNameError = null
            }

            if(!isEditing) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .verticalScroll(scrollState)
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Profile Image with Edit Pencil
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            if(id == prefsManager.getUserId())
                            {
                                ProfileImageWithEditIcon(
                                    profileImageUrl = profileImageUrl,
                                    selectedImageUri = selectedImageUri,
                                    isUploading = isUploadingImage, // ✅ Pass upload state
                                    onImageClick = {
                                        showImageSourceDialog = true // ✅ Show dialog instead
                                    }
                                )
                            }
                            else {
                                ProfileImageSection(
                                    profileImageUrl = profileImageUrl,
                                    selectedImageUri = selectedImageUri,
                                    onImageClick = {}
                                )
                            }
                        }

                        if(id == prefsManager.getUserId() && selectedImageUri != null) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Cancel button
                                OutlinedButton(
                                    onClick = {
                                        selectedImageUri = null
                                        profileImageUrl = originalImageUrl // ✅ Restore original
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    enabled = !isUploadingImage,
                                    border = BorderStroke(2.dp, Black),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Black
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Otkaži")
                                }

                                // Upload button
                                Button(
                                    onClick = {
                                        // ✅ Store current URL before upload
                                        originalImageUrl = profileImageUrl
                                        viewModel.updateProfileImage(context, selectedImageUri)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    enabled = !isUploadingImage,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Yellow,
                                        contentColor = Black
                                    ),
                                    border = BorderStroke(2.dp, Black)
                                ) {
                                    if (isUploadingImage) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Black,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Ažuriraj")
                                    }
                                }
                            }
                        }

                        if (isUploadingImage) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Ažuriranje...",
                                style = MaterialTheme.typography.bodySmall,
                                color = PurplePrimary
                            )
                        }

                        uploadError?.let { error ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = error,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = {
                                            viewModel.clearUploadError()
                                            // ✅ Restore original image when clearing error
                                            profileImageUrl = originalImageUrl
                                            selectedImageUri = null
                                        }
                                    ) {
                                        Text("Zatvori", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        if (showImageSourceDialog) {
                            AlertDialog(
                                onDismissRequest = { showImageSourceDialog = false },
                                title = { Text("Izaberite izvor slike") },
                                text = { Text("Odakle želite da dodate fotografiju?") },
                                confirmButton = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        TextButton(
                                            onClick = {
                                                showImageSourceDialog = false
                                                launchCamera()
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.CameraAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = PurplePrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Kamera")
                                        }

                                        TextButton(
                                            onClick = {
                                                showImageSourceDialog = false
                                                galleryLauncher.launch("image/*")
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.PhotoLibrary,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = PurplePrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Galerija")
                                        }
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showImageSourceDialog = false }) {
                                        Text("Otkaži")
                                    }
                                }
                            )
                        }

// ✅ Permission denied dialog
                        if (showPermissionDeniedDialog) {
                            AlertDialog(
                                onDismissRequest = { showPermissionDeniedDialog = false },
                                title = { Text("Dozvola odbijena") },
                                text = {
                                    Text("Aplikacija nema dozvolu za pristup kameri. Molimo omogućite dozvolu u podešavanjima.")
                                },
                                confirmButton = {
                                    TextButton(onClick = { showPermissionDeniedDialog = false }) {
                                        Text("U redu")
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Name - Centered
                        Text(
                            text = "${userProfile!!.firstName} ${userProfile!!.lastName}",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // University Info - Centered
                        Text(
                            text = "${userProfile!!.universityName}, ${userProfile!!.facultyName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.DarkGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "${userProfile!!.programName}, ${userProfile!!.city}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.DarkGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Report/Block buttons for other users
                        if(id != prefsManager.getUserId()) {
                            // Invite to Meeting Button
                            if (!isBlocked && !blockCheckLoading) {
                                Button(
                                    onClick = { showInviteDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurplePrimary
                                    ),
                                    border = BorderStroke(2.dp, Black)
                                ) {
                                    Icon(
                                        Icons.Default.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Pozovi na sastanak",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            // Report and Block Buttons Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                //.padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Report Button
                                OutlinedButton(
                                    onClick = { showReportDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(
                                        Icons.Default.Report,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Prijavi",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }

                                // Block Button
                                OutlinedButton(
                                    onClick = { showBlockDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(
                                        Icons.Default.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Blokiraj",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            // Dialogs
                            if (showReportDialog) {
                                ReportUserDialog(
                                    userId = userProfile!!.id,
                                    userName = userProfile!!.firstName + " " + userProfile!!.lastName,
                                    onDismiss = { showReportDialog = false },
                                    onReportSuccess = {}
                                )
                            }

                            if (showBlockDialog) {
                                BlockUserDialog(
                                    userId = userProfile!!.id,
                                    userName = userProfile!!.firstName + " " + userProfile!!.lastName,
                                    onDismiss = { showBlockDialog = false },
                                    onBlockSuccess = {
                                        coroutineScope.launch {
                                            showAfterMessage = true
                                            delay(3000)
                                            navController.navigate(Routes.HomeTab) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }
                                    }
                                )
                            }

                            if(showAfterMessage){
                                AlertDialog(
                                    onDismissRequest = { },
                                    title = { Text("✅ Uspešno") },
                                    text = {
                                        Text("Povratak na početni ekran...")
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            navController.navigate(Routes.HomeTab) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }) {
                                            Text("Idi odmah")
                                        }
                                    }
                                )
                            }
                        }else {
                            // ✅ NEW: Action Buttons for Own Profile
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {

                                // Blocked Users Button
                                Button(
                                    onClick = {
                                        navController.navigate(Routes.BlockedUsers)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Yellow
                                    ),
                                    border = BorderStroke(2.dp, Black)
                                ) {
                                    Icon(
                                        Icons.Default.Block,
                                        contentDescription = null,
                                        tint = Black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Blokirani",
                                        color = Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }

                                // Chat Button
                                Button(
                                    onClick = onChatClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurplePrimary
                                    ),
                                    border = BorderStroke(2.dp, Black)
                                ) {
                                    Icon(
                                        Icons.Default.Chat,
                                        contentDescription = null,
                                        tint = OffWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Chat",
                                        color = OffWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Interests Card with Edit Icon
                        InterestsBlockWithEdit(
                            title = "Interesovanja",
                            chips = allInterests.filter { interest ->
                                userProfile!!.userInterests.contains(interest.id)
                            }.map { interest -> interest.name },
                            textColor = Black,
                            color = Yellow,
                            showEditButton = id == prefsManager.getUserId(),
                            onEditClick = onInterestsClick
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Action Buttons - Only for own profile
                        if(id == prefsManager.getUserId()) {
                            ProfileActionButtons(
                                onEditProfile = { isEditing = true },
                                onChangePassword = { isPassword = true },
                                onLogout = {
                                    prefsManager.clearAll()
                                    logOutNav!!.navigate(Routes.Login){
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
            else {
                // Edit Mode
                LaunchedEffect(userProfile) {
                    selectedUniversity = allUniversities.find { university -> university.name == userProfile!!.universityName }
                    selectedFaculty = allFaculties.find { faculty -> faculty.name == userProfile!!.facultyName }
                    selectedProgram = allPrograms.find { program -> program.name == userProfile!!.programName }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(scrollState)
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = editedFirstName,
                            onValueChange = { newValue ->
                                // Dozvoli samo slova i razmake, maksimalno 17 karaktera
                                if (newValue.length <= 17 && (newValue.isEmpty() || newValue.all { it.isLetter() || it.isWhitespace() })) {
                                    editedFirstName = newValue
                                    // Validacija i postavljanje error poruke
                                    firstNameError = when {
                                        newValue.trim().isEmpty() -> null
                                        newValue.trim().length < 3 -> "Ime mora imati najmanje 3 slova"
                                        else -> null
                                    }
                                }
                            },
                            label = { Text("Ime") },
                            placeholder = { Text("Unesite vaše ime (3-17 slova)") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PurplePrimary,
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true,
                            isError = firstNameError != null,
                            supportingText = {
                                if (firstNameError != null) {
                                    Text(
                                        text = firstNameError!!,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        )

                        OutlinedTextField(
                            value = editedLastName,
                            onValueChange = { newValue ->
                                // Dozvoli samo slova i razmake, maksimalno 17 karaktera
                                if (newValue.length <= 17 && (newValue.isEmpty() || newValue.all { it.isLetter() || it.isWhitespace() })) {
                                    editedLastName = newValue
                                    // Validacija i postavljanje error poruke
                                    lastNameError = when {
                                        newValue.trim().isEmpty() -> null
                                        newValue.trim().length < 3 -> "Prezime mora imati najmanje 3 slova"
                                        else -> null
                                    }
                                }
                            },
                            label = { Text("Prezime") },
                            placeholder = { Text("Unesite vaše prezime (3-17 slova)") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PurplePrimary,
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true,
                            isError = lastNameError != null,
                            supportingText = {
                                if (lastNameError != null) {
                                    Text(
                                        text = lastNameError!!,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        )

                        ExposedDropdownMenuBox(
                            expanded = isGenderExpanded,
                            onExpandedChange = { isGenderExpanded = !isGenderExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = editedGender,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pol") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isGenderExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PurplePrimary,
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = isGenderExpanded,
                                onDismissRequest = { isGenderExpanded = false }
                            ) {
                                genders.forEach { gender ->
                                    DropdownMenuItem(
                                        text = { Text(gender) },
                                        onClick = {
                                            editedGender = gender
                                            isGenderExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = isCityExpanded,
                            onExpandedChange = { isCityExpanded = !isCityExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = editedCity,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Grad") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCityExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PurplePrimary,
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = isCityExpanded,
                                onDismissRequest = { isCityExpanded = false }
                            ) {
                                cities.forEach { city ->
                                    DropdownMenuItem(
                                        text = { Text(city) },
                                        onClick = {
                                            editedCity = city
                                            isCityExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = isStudyLevelExpanded,
                            onExpandedChange = { isStudyLevelExpanded = !isStudyLevelExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = editedStudyLevel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Nivo studija") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isStudyLevelExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PurplePrimary,
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = isStudyLevelExpanded,
                                onDismissRequest = { isStudyLevelExpanded = false }
                            ) {
                                studyLevels.forEach { level ->
                                    DropdownMenuItem(
                                        text = { Text(level) },
                                        onClick = {
                                            editedStudyLevel = level
                                            isStudyLevelExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = isUniExpanded,
                            onExpandedChange = { isUniExpanded = !isUniExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = selectedUniversity?.name ?: "Izaberite Univerzitet",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Univerzitet") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isUniExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = isUniExpanded,
                                onDismissRequest = { isUniExpanded = false }
                            ) {
                                allUniversities.forEach { university ->
                                    DropdownMenuItem(
                                        text = { Text(university.name) },
                                        onClick = {
                                            selectedUniversity = university
                                            selectedFaculty = null
                                            selectedProgram = null
                                            isUniExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = isFacultyExpanded,
                            onExpandedChange = { isFacultyExpanded = !isFacultyExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = selectedFaculty?.name ?: "Izaberite Fakultet",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Fakultet") },
                                enabled = selectedUniversity != null,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isFacultyExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = isFacultyExpanded,
                                onDismissRequest = { isFacultyExpanded = false }
                            ) {
                                filteredFaculties.forEach { faculty ->
                                    DropdownMenuItem(
                                        text = { Text(faculty.name) },
                                        onClick = {
                                            selectedFaculty = faculty
                                            selectedProgram = null
                                            isFacultyExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = isProgramExpanded,
                            onExpandedChange = { isProgramExpanded = !isProgramExpanded },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = selectedProgram?.name ?: "Izaberite Program",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Program") },
                                enabled = selectedFaculty != null,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isProgramExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = isProgramExpanded,
                                onDismissRequest = { isProgramExpanded = false }
                            ) {
                                filteredPrograms.forEach { program ->
                                    DropdownMenuItem(
                                        text = { Text(allPrograms.find { studyProgram -> studyProgram.id == program.studyProgramId }!!.name )},
                                        onClick = {
                                            selectedProgram = allPrograms.find { studyProgram -> studyProgram.id == program.studyProgramId }!!
                                            isProgramExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { updateProfile() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PurplePrimary,
                                contentColor = OffWhite
                            ),
                            border = BorderStroke(2.dp, Black),
                            enabled = firstNameError == null && lastNameError == null &&
                                    editedFirstName.trim().length >= 3 &&
                                    editedLastName.trim().length >= 3
                        ) {
                            Text("Sačuvaj promene")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                isEditing = false
                                firstNameError = null
                                lastNameError = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            border = BorderStroke(2.dp, Black)
                        ) {
                            Text("Otkaži", color = Black)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
        else {
            Text("Greška pri učitavanju profila.")
        }

        // Password Change Screen
        if (isPassword) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Promena lozinke",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                PasswordTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        currentPasswordError = null
                    },
                    label = "Trenutna šifra",
                    error = currentPasswordError
                )

                PasswordTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        newPasswordError = null
                    },
                    label = "Nova šifra",
                    error = newPasswordError
                )

                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        confirmPasswordError = null
                    },
                    label = "Potvrdi novu šifru",
                    error = confirmPasswordError
                )

                Spacer(Modifier.height(24.dp))

                // Success message
                if (passwordChangeSuccess) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF4CAF50))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Šifra je uspešno promenjena!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Error message
                if (passwordChangeError != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = passwordChangeError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                Button(
                    onClick = {
                        coroutineScope.launch {
                            // Reset error states
                            currentPasswordError = null
                            newPasswordError = null
                            confirmPasswordError = null
                            passwordChangeSuccess = false
                            passwordChangeError = null

                            // Validate current password
                            if (currentPassword.isBlank()) {
                                currentPasswordError = "Trenutna šifra je obavezna"
                                return@launch
                            }

                            // Validate new password
                            val newPasswordValidation = validatePasswordRequirements(newPassword)
                            if (newPasswordValidation != null) {
                                newPasswordError = newPasswordValidation
                                return@launch
                            }

                            // Check if passwords match
                            if (newPassword != confirmPassword) {
                                confirmPasswordError = "Šifre se ne podudaraju"
                                return@launch
                            }

                            try {
                                isChangingPassword = true

                                val dto = ChangePasswordDto(
                                    userId = id,
                                    currentPassword = currentPassword,
                                    newPassword = newPassword
                                )

                                Log.d("ProfileScreen", "Sending password change request for user: $id")

                                // Call API with Response wrapper
                                val response = RetrofitClient.apiService.changePassword(dto)

                                if (response.isSuccessful) {
                                    // HTTP 200 OK
                                    val body = response.body()
                                    Log.d("ProfileScreen", "Password change response - Success: ${body?.success}, Message: ${body?.message}")

                                    if (body?.success == true) {
                                        Log.d("ProfileScreen", "Password changed successfully")
                                        // Show success message
                                        passwordChangeSuccess = true

                                        // Clear fields after short delay
                                        delay(2000)
                                        currentPassword = ""
                                        newPassword = ""
                                        confirmPassword = ""

                                        // Hide success message after another delay
                                        delay(1000)
                                        passwordChangeSuccess = false
                                    } else {
                                        // success = false in response body
                                        Log.e("ProfileScreen", "Password change failed: ${body?.message}")
                                        currentPasswordError = body?.message ?: "Nepoznata greška"
                                    }
                                } else {
                                    // HTTP error (400, 401, 500, etc.)
                                    Log.e("ProfileScreen", "HTTP Error ${response.code()}: ${response.message()}")

                                    // Try to parse error body
                                    try {
                                        val errorBody = response.errorBody()?.string()
                                        Log.e("ProfileScreen", "Error body: $errorBody")

                                        // Parse JSON error response
                                        if (errorBody != null && errorBody.contains("message")) {
                                            val messagePattern = """"message"\s*:\s*"([^"]+)"""".toRegex()
                                            val matchResult = messagePattern.find(errorBody)
                                            val errorMessage = matchResult?.groupValues?.get(1) ?: "Greška pri promeni šifre"

                                            // Show error based on content
                                            if (errorMessage.contains("neispravna", ignoreCase = true) ||
                                                errorMessage.contains("Trenutna", ignoreCase = true)) {
                                                currentPasswordError = errorMessage
                                            } else {
                                                passwordChangeError = errorMessage
                                            }
                                        } else {
                                            currentPasswordError = "Greška: ${response.message()}"
                                        }
                                    } catch (parseError: Exception) {
                                        Log.e("ProfileScreen", "Failed to parse error body", parseError)
                                        currentPasswordError = "Greška pri promeni šifre"
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("ProfileScreen", "Exception during password change: ${e.message}", e)
                                passwordChangeError = "Greška pri promeni šifre: ${e.message}"
                            } finally {
                                isChangingPassword = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurplePrimary,
                        contentColor = OffWhite
                    ),
                    border = BorderStroke(2.dp, Black),
                    enabled = !isChangingPassword
                ) {
                    if (isChangingPassword) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = OffWhite
                        )
                    } else {
                        Text("Sačuvaj novu šifru")
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { isPassword = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    border = BorderStroke(2.dp, Black)
                ) {
                    Text("Otkaži", color = Black)
                }
            }
        }
    }
}

// New Composable: Profile Image with Edit Pencil Icon
@Composable
fun ProfileImageWithEditIcon(
    profileImageUrl: String?,
    selectedImageUri: Uri?,
    isUploading: Boolean = false, // ✅ Add upload state
    onImageClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.BottomEnd
    ) {
        // ✅ Use selectedImageUri if available, otherwise use profileImageUrl
        val imageSource = selectedImageUri ?: profileImageUrl

        Box(
            modifier = Modifier.size(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberAsyncImagePainter(model = imageSource),
                contentDescription = "Slika profila",
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isUploading, onClick = onImageClick),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )

            // ✅ Show loading overlay when uploading
            if (isUploading) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                }
            }
        }

        // Edit pencil icon overlay
        if (!isUploading) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .shadow(4.dp, CircleShape)
                    .background(PurplePrimary, CircleShape)
                    .clickable(onClick = onImageClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Izmeni sliku",
                    tint = OffWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// New Composable: Interests Block with Edit Button
@Composable
fun InterestsBlockWithEdit(
    title: String,
    chips: List<String>,
    textColor: Color,
    color: Color,
    showEditButton: Boolean,
    onEditClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = BorderStroke(width = 2.dp, color = Black),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge
                    )

                    if (showEditButton) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Izmeni interesovanja",
                                tint = PurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chips.forEach { interest ->
                        InterestChip(text = interest, textColor = textColor, backgroundColor = color)
                    }
                }
            }
        }
    }
}

// New Composable: Profile Action Buttons
@Composable
fun ProfileActionButtons(
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = BorderStroke(width = 2.dp, color = Black),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Edit Profile Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditProfile)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Izmeni profil",
                    tint = PurplePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Izmeni profil",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            // Divider
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = Color.LightGray
            )

            // Change Password Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onChangePassword)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Izmeni šifru",
                    tint = PurplePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Izmeni šifru",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            // Divider
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = Color.LightGray
            )

            // Logout Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onLogout)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Odjavi se",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Odjavi se",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun InterestsBlock(title: String, chips: List<String>, textColor: Color, color: Color) {
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        border = BorderStroke(
            width = 2.dp,
            color = Black
        ),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            FlowRow(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { interest ->
                    InterestChip(text = interest, textColor = textColor ,backgroundColor = color)
                }
            }
        }
    }
}

@Composable
fun ProfileImageSection(
    profileImageUrl: String?,
    selectedImageUri: Uri?,
    onImageClick: () -> Unit
) {
    val imageSource = selectedImageUri ?: profileImageUrl

    Image(
        painter = rememberAsyncImagePainter(
            model = imageSource
        ),
        contentDescription = "Slika profila",
        modifier = Modifier
            .size(120.dp)
            .clip(CircleShape)
            .clickable(onClick = onImageClick),
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center
    )
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String? = null
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            isError = error != null,
            trailingIcon = {
                val image = if (passwordVisible)
                    Icons.Filled.Visibility
                else
                    Icons.Filled.VisibilityOff

                val description = if (passwordVisible) "Sakrij šifru" else "Prikaži šifru"

                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(imageVector = image, contentDescription = description)
                }
            },
            supportingText = {
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        )
    }
}

@Composable
fun BlockedProfileScreen(
    userName: String,
    iBlockedThem: Boolean,
    theyBlockedMe: Boolean,
    onUnblock: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhite)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Block,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = Color.Gray
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = if (iBlockedThem) "Blokirao si $userName" else "$userName te je blokirao",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Black
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = when {
                iBlockedThem -> "Nećete se videti u pretrazi niti u preporukama. Ne možete slati poruke jedan drugom."
                theyBlockedMe -> "Ovaj korisnik ne može videti tvoj profil niti ti slati poruke."
                else -> "Blokiran si od pregledanja ovog profila."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = Black.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(32.dp))

        if (iBlockedThem) {
            Button(
                onClick = onUnblock,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary
                )
            ) {
                Text("Odblokiraj korisnika")
            }

            Spacer(Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = onBack,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Black
            )
        ) {
            Text("Nazad")
        }
    }
}