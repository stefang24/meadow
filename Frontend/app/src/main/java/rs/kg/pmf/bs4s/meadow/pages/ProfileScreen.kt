package rs.kg.pmf.bs4s.meadow.pages

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import rs.kg.pmf.bs4s.meadow.ui.theme.*
import kotlin.math.log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Report
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.components.BlockUserDialog
import rs.kg.pmf.bs4s.meadow.components.ReportUserDialog
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, id: Long, onInterestsClick: () -> Unit, onChatClick: () -> Unit, viewModel: ApiViewModel = viewModel(factory = ApiViewModelFactory), logOutNav: NavController? = null) {


    val context = LocalContext.current

    val prefsManager = remember { SharedPreferencesManager(context) }

    LaunchedEffect(key1 = Unit) {
        viewModel.fetchUserProfile(id)
    }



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

    val isUploadingImage by viewModel.isUploadingImage.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()

    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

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

    var profileImageUrl by rememberSaveable { mutableStateOf(userProfile?.picture) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    LaunchedEffect(userProfile?.picture) {
        if (userProfile?.picture != null) {
            profileImageUrl = BASE_IMAGE_URL + userProfile!!.picture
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
        if(selectedUniversity == null || selectedFaculty == null || selectedProgram == null)
        {
            return;
        }
        userProfile!!.facultyStudyProgramId = filteredPrograms.find { program ->
            program.facultyId == selectedFaculty!!.id && program.studyProgramId == selectedProgram!!.id
        }!!.id
        userProfile!!.universityName = selectedUniversity!!.name;
        userProfile!!.facultyName = selectedFaculty!!.name;
        userProfile!!.programName = selectedProgram!!.name;
        userProfile!!.firstName = editedFirstName;
        userProfile!!.lastName = editedLastName;
        userProfile!!.gender = editedGender
        userProfile!!.city = editedCity
        userProfile!!.studyLevel = editedStudyLevel
        viewModel.updateProfile(userProfile!!);
        isEditing = !isEditing;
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
                profileImageUrl = BASE_IMAGE_URL + userProfile!!.picture
                selectedUniversity = allUniversities.find { university -> university.name == userProfile!!.universityName }
                selectedFaculty = allFaculties.find { faculty -> faculty.name == userProfile!!.facultyName }
                selectedProgram = allPrograms.find { program -> program.name == userProfile!!.programName }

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
                            .padding(horizontal = 24.dp)
                            .verticalScroll(scrollState)
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column (horizontalAlignment = Alignment.CenterHorizontally){

                            if(id == prefsManager.getUserId())
                            {
                                ProfileImageSection(
                                    profileImageUrl = profileImageUrl,
                                    selectedImageUri = selectedImageUri,
                                    onImageClick = {
                                        imagePickerLauncher.launch("image/*")
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                if(selectedImageUri != null)
                                {
                                    Button(
                                        onClick = {
                                            viewModel.updateProfileImage(context, selectedImageUri)
                                            selectedImageUri = null
                                        },
                                        modifier = Modifier.height(40.dp),
                                        enabled = !isUploadingImage,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Yellow,
                                            contentColor = Black
                                        ),
                                        border = BorderStroke(2.dp, Black)
                                    ) {
                                        if (!isUploadingImage) {
                                            Text("Ažuriraj sliku")
                                        }
                                    }
                                }
                                if (isUploadingImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Black
                                    )
                                    Text("Ažuriranje...")
                                }
                                uploadError?.let { error ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = error,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { viewModel.clearUploadError() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.Red,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("Zatvori")
                                    }
                                }
                            }
                            else {
                                ProfileImageSection(
                                    profileImageUrl = profileImageUrl,
                                    selectedImageUri = selectedImageUri,
                                    onImageClick = {
                                    }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                FlowRow(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(onClick = { showReportDialog = true }) {
                                        Icon(Icons.Default.Report, "Report")
                                    }

                                    IconButton(onClick = { showBlockDialog = true }) {
                                        Icon(Icons.Default.Block, "Block")
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                if (showReportDialog) {
                                    ReportUserDialog(
                                        userId = userProfile!!.id,
                                        userName = userProfile!!.firstName + " " + userProfile!!.lastName,
                                        onDismiss = { showReportDialog = false },
                                        onReportSuccess = {
                                            // Show success message
                                        }
                                    )
                                }

                                if (showBlockDialog) {
                                    BlockUserDialog(
                                        userId = userProfile!!.id,
                                        userName = userProfile!!.firstName + " " + userProfile!!.lastName,
                                        onDismiss = { showBlockDialog = false },
                                        onBlockSuccess = {
                                            // Navigate back or refresh
                                        }
                                    )
                                }
                            }


                            Text(
                                text = userProfile!!.firstName + " " +userProfile!!.lastName,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = userProfile!!.universityName + ", " + userProfile!!.facultyName + ", "+ userProfile!!.programName + ", " + userProfile!!.city,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.DarkGray,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            if(id == prefsManager.getUserId())
                            {
                                Button(onClick = onInterestsClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurplePrimary,
                                        contentColor = OffWhite
                                    ), border = BorderStroke(2.dp, Black)) {
                                    Text("Moji interesi")
                                }
                            }


                            Spacer(modifier = Modifier.height(24.dp))

                            InterestsBlock(
                                title = "Interesovanja",
                                chips = allInterests.filter { interest ->
                                    userProfile!!.userInterests.contains(interest.id)
                                }.map { interest -> interest.name },
                                textColor = Black,
                                color = Yellow
                            )
                        }
                        if(id == prefsManager.getUserId())
                        {
                            Button(
                                onClick = { isEditing = !isEditing },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary,
                                    contentColor = OffWhite
                                ), border = BorderStroke(2.dp, Black)
                            ) {
                                Text("Izmeni profil")
                            }
                            Button(
                                onClick = { isPassword = !isPassword },
                                modifier = Modifier
                                    .height(40.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary,
                                    contentColor = OffWhite
                                ), border = BorderStroke(2.dp, Black)
                            ) {
                                Text("Izmeni šifru")
                            }

                            Button(
                                onClick = { prefsManager.clearAll()
                                          logOutNav!!.navigate(Routes.Login){
                                              popUpTo(0) { inclusive = true }
                                              launchSingleTop = true
                                          }},
                                modifier = Modifier
                                    .height(40.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Yellow,
                                    contentColor = Black
                                ), border = BorderStroke(2.dp, Black)
                            ) {
                                Text("Logout")
                            }
                        }
                    }
                }
            }
            else {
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

                        OutlinedTextField(
                            value = editedFirstName,
                            onValueChange = { editedFirstName = it },
                            label = { Text("Ime") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )

                        OutlinedTextField(
                            value = editedLastName,
                            onValueChange = { editedLastName = it },
                            label = { Text("Prezime") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )

                        OutlinedTextField(
                            value = editedGender,
                            onValueChange = { editedGender = it },
                            label = { Text("Pol") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )

                        OutlinedTextField(
                            value = editedCity,
                            onValueChange = { editedCity = it },
                            label = { Text("Grad") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )

                        OutlinedTextField(
                            value = editedStudyLevel,
                            onValueChange = { editedStudyLevel = it },
                            label = { Text("Nivo studija") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )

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

                        Button(
                            onClick = { updateProfile() },
                            modifier = Modifier
                                .padding(24.dp)
                                .height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PurplePrimary,
                                contentColor = OffWhite
                            ), border = BorderStroke(2.dp, Black)
                        ) {
                            Text("Sacuvaj")
                        }
                        Button(
                            onClick = { isEditing = !isEditing },
                            modifier = Modifier
                                .height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Yellow,
                                contentColor = Black
                            ), border = BorderStroke(2.dp, Black)
                        ) {
                            Text("Otkaži")
                        }
                    }
                }

            }
        }
        else {
            Text("Greška pri učitavanju profila.")
        }
        if (isPassword) {
            Column(Modifier.padding(top = 120.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {

                PasswordTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = "Trenutna šifra"
                )

                PasswordTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = "Nova šifra"
                )

                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = "Potvrdi novu šifru"
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (newPassword != confirmPassword) {
                            Log.e("Password", "Nove šifre se ne podudaraju!")
                            return@Button
                        }
                        if (newPassword.isBlank() || currentPassword.isBlank()) {
                            Log.e("Password", "Sva polja su obavezna!")
                            return@Button
                        }

                        val dto = ChangePasswordDto(
                            userId = id,
                            currentPassword = currentPassword,
                            newPassword = newPassword
                        )
                        viewModel.changePassword(dto)

                        currentPassword = ""
                        newPassword = ""
                        confirmPassword = ""
                        isPassword = !isPassword
                    }
                ) {
                    Text("Sačuvaj novu šifru")
                }
                Button(
                    onClick = { isPassword = !isPassword },
                    modifier = Modifier
                        .height(40.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Yellow,
                        contentColor = Black
                    ), border = BorderStroke(2.dp, Black)
                ) {
                    Text("Otkaži")
                }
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
fun PasswordTextField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}