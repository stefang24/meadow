package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import rs.kg.pmf.bs4s.meadow.models.UserProfile
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.newSingleThreadContext
import rs.kg.pmf.bs4s.meadow.Views.ProfileViewModel
import rs.kg.pmf.bs4s.meadow.models.Faculty
import rs.kg.pmf.bs4s.meadow.models.StudyProgram
import rs.kg.pmf.bs4s.meadow.models.University
import rs.kg.pmf.bs4s.meadow.profileViewModelFactory
import rs.kg.pmf.bs4s.meadow.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, onInterestsClick: () -> Unit, viewModel: ProfileViewModel = viewModel(factory = profileViewModelFactory),) {

    val userProfile by viewModel.userProfile.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var editedFirstName by rememberSaveable { mutableStateOf("") }
    var editedLastName by rememberSaveable { mutableStateOf("") }
    var editedGender by rememberSaveable { mutableStateOf("") }
    var editedCity by rememberSaveable { mutableStateOf("") }
    var editedStudyLevel by rememberSaveable { mutableStateOf("") }

    val allPrograms = listOf<StudyProgram>(StudyProgram(1,"SI", null))
    val allFaculties = listOf<Faculty>(Faculty(1,"PMF","KG", 1, null, null))
    val allUniversities = listOf<University>(University(1,"Univerzitet u KG","Kragujevac",allFaculties)) // List<University>


    // --- STANJA ZA IZBOR I PRIKAZ ---
    var selectedUniversity by rememberSaveable { mutableStateOf<University?>(null) }
    var selectedFaculty by rememberSaveable { mutableStateOf<Faculty?>(null) }
    var selectedProgram by rememberSaveable { mutableStateOf<StudyProgram?>(null) }

    var isUniExpanded by remember { mutableStateOf(false) }
    var isFacultyExpanded by remember { mutableStateOf(false) }
    var isProgramExpanded by remember { mutableStateOf(false) }


    fun updateProfile() {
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
            TopAppBar(title = { Text("Moj Profil") })
        }
    ) { paddingValues ->
        if (isLoading) {
            CircularProgressIndicator()
        } else if(userProfile != null){
            LaunchedEffect(userProfile) {
                editedFirstName = userProfile!!.firstName
                editedLastName = userProfile!!.lastName
                editedGender = userProfile!!.gender
                editedCity = userProfile!!.city
                editedStudyLevel = userProfile!!.studyLevel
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
                            Image(
                                painter = rememberAsyncImagePainter("https://static.vecteezy.com/system/resources/thumbnails/035/857/779/small/people-face-avatar-icon-cartoon-character-png.png"),
                                contentDescription = "Profilna slika",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(12.dp))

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

                            Button(onClick = onInterestsClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary,
                                    contentColor = OffWhite
                                ), border = BorderStroke(2.dp, Black)) {
                                Text("Moji interesi")
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            InterestsBlock(
                                title = "Akademska interesovanja",
                                chips = listOf("AI", "ML"),
                                textColor = Color.White,
                                color = PurplePrimary
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            InterestsBlock(
                                title = "Hobi interesovanja",
                                chips = listOf("AI", "ML"),
                                textColor = Black,
                                color = Yellow
                            )
                        }
                    }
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
                }
            }
            else {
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
                                            // 💡 LOGIKA ZA KASKADU
                                            selectedUniversity = university
                                            selectedFaculty = null // Resetujemo niži nivo
                                            selectedProgram = null // Resetujemo najniži nivo
                                            isUniExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // =======================================================
                        // 2. Dropdown za Fakultet (Aktivan samo ako je Uni izabran)
                        // =======================================================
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
                                // Onemogućavamo meni ako Univerzitet nije izabran
                                enabled = selectedUniversity != null,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isFacultyExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = isFacultyExpanded,
                                onDismissRequest = { isFacultyExpanded = false }
                            ) {
                                allFaculties.forEach { faculty ->
                                    DropdownMenuItem(
                                        text = { Text(faculty.name) },
                                        onClick = {
                                            // 💡 LOGIKA ZA KASKADU
                                            selectedFaculty = faculty
                                            selectedProgram = null // Resetujemo niži nivo
                                            isFacultyExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        //program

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
                                allPrograms.forEach { program ->
                                    DropdownMenuItem(
                                        text = { Text(program.name) },
                                        onClick = {
                                            // 💡 LOGIKA ZA KASKADU
                                            selectedProgram = program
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { interest ->
                    InterestChip(text = interest, textColor = textColor ,backgroundColor = color)
                }
            }
        }
    }
}