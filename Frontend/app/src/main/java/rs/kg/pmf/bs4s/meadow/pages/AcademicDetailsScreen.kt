package rs.kg.pmf.bs4s.meadow.pages

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.Views.AcademicDetailsViewModel
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.ui.components.SearchableDropdown
import rs.kg.pmf.bs4s.meadow.ui.components.SimpleDropdown
import androidx.core.content.FileProvider
import android.content.Context
import java.io.File
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

@Composable
fun AcademicDetailsScreen(
    navController: NavController,
    viewModel: AcademicDetailsViewModel
) {
    val universities by viewModel.filteredUniversities.collectAsState(initial = emptyList())
    val selectedUni by viewModel.selectedUniversity

    val faculties by viewModel.faculties.collectAsState(initial = emptyList())
    val selectedFac by viewModel.selectedFaculty
    val loadingFac by viewModel.isLoadingFaculties

    val programs by viewModel.programs.collectAsState(initial = emptyList())
    val selectedProg by viewModel.selectedProgram
    val loadingProg by viewModel.isLoadingPrograms

    val loading by viewModel.loading
    val error by viewModel.error

    val selectedImageUri by viewModel.selectedImageUri

    val cities = listOf("Beograd", "Novi Sad", "Kragujevac", "Niš", "Subotica")

    val studyLevels = listOf(
        "OAS1", "OAS2", "OAS3", "OAS4", "OAS5", "OAS6",
        "MAS1", "MAS2",
        "DAS1", "DAS2", "DAS3"
    )

    val genders = listOf("Muški", "Ženski", "Ne želim da navedem")

    val studyYears = remember(viewModel.selectedLevel.value) {
        val level = viewModel.selectedLevel.value
        when {
            level == null -> emptyList()
            level.startsWith("OAS") -> listOf("1", "2", "3", "4", "5", "6")
            level.startsWith("MAS") -> listOf("1", "2")
            level.startsWith("DAS") -> listOf("1", "2", "3")
            else -> emptyList()
        }
    }

    // Provera da li je forma validna za omogućavanje dugmeta
    val isFormComplete = remember(
        viewModel.firstName.value,
        viewModel.lastName.value,
        selectedUni,
        selectedFac,
        selectedProg,
        viewModel.selectedCity.value,
        viewModel.selectedLevel.value,
        viewModel.selectedYear.value,
        viewModel.selectedGender.value,
        selectedImageUri
    ) {
        viewModel.firstName.value.isNotBlank() &&
                viewModel.lastName.value.isNotBlank() &&
                selectedUni != null &&
                selectedFac != null &&
                selectedProg != null &&
                viewModel.selectedCity.value != null &&
                viewModel.selectedLevel.value != null &&
                viewModel.selectedYear.value != null &&
                viewModel.selectedGender.value != null &&
                selectedImageUri != null
    }

    LaunchedEffect(viewModel.selectedLevel.value) {
        if (viewModel.selectedYear.value != null && !studyYears.contains(viewModel.selectedYear.value)) {
            viewModel.selectedYear.value = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Akademski Podaci",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF1F1F1F),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Popunite sve potrebne informacije o vašim studijama",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }

        // IME TextField
        OutlinedTextField(
            value = viewModel.firstName.value,
            onValueChange = { newValue ->
                // Dozvoli samo slova i razmake, maksimalno 17 karaktera
                if (newValue.length <= 17 && (newValue.isEmpty() || newValue.all { it.isLetter() || it.isWhitespace() })) {
                    viewModel.firstName.value = newValue
                }
            },
            label = { Text("Ime *") },
            placeholder = { Text("Unesite vaše ime (3-17 slova)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = Color(0xFFE0E0E0)
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            singleLine = true
        )

        // PREZIME TextField
        OutlinedTextField(
            value = viewModel.lastName.value,
            onValueChange = { newValue ->
                // Dozvoli samo slova i razmake, maksimalno 17 karaktera
                if (newValue.length <= 17 && (newValue.isEmpty() || newValue.all { it.isLetter() || it.isWhitespace() })) {
                    viewModel.lastName.value = newValue
                }
            },
            label = { Text("Prezime *") },
            placeholder = { Text("Unesite vaše prezime (3-17 slova)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = Color(0xFFE0E0E0)
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            singleLine = true
        )

        SearchableDropdown(
            label = "Univerzitet *",
            placeholder = "Pretražite univerzitete...",
            items = universities,
            selectedItem = selectedUni,
            onQueryChange = viewModel::onUniversityQueryChanged,
            onItemSelect = viewModel::selectUniversity
        )

        SimpleDropdown(
            label = "Fakultet *",
            placeholder = selectedUni?.let { "Odaberite fakultet" } ?: "Prvo odaberite univerzitet",
            items = faculties,
            selectedItem = selectedFac,
            isLoading = loadingFac,
            itemLabel = { it.name },
            onItemSelected = viewModel::selectFaculty
        )

        SimpleDropdown(
            label = "Studijski program *",
            placeholder = selectedFac?.let { "Odaberite program" } ?: "Prvo odaberite fakultet",
            items = programs,
            selectedItem = selectedProg,
            isLoading = loadingProg,
            itemLabel = { it.name },
            onItemSelected = viewModel::selectProgram
        )

        SimpleDropdown(
            label = "Grad *",
            placeholder = "Odaberite grad",
            items = cities,
            selectedItem = viewModel.selectedCity.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedCity.value = it }
        )

        SimpleDropdown(
            label = "Nivo studija *",
            placeholder = "Odaberite nivo",
            items = studyLevels,
            selectedItem = viewModel.selectedLevel.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedLevel.value = it }
        )

        SimpleDropdown(
            label = "Godina studija *",
            placeholder = viewModel.selectedLevel.value?.let { "Odaberite godinu" } ?: "Prvo odaberite nivo",
            items = studyYears,
            selectedItem = viewModel.selectedYear.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedYear.value = it }
        )

        SimpleDropdown(
            label = "Pol *",
            placeholder = "Odaberite pol",
            items = genders,
            selectedItem = viewModel.selectedGender.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedGender.value = it }
        )

        Spacer(Modifier.height(24.dp))

        ImagePickerSection(
            selectedImageUri = selectedImageUri,
            onImageSelected = { uri -> viewModel.selectImage(uri) },
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // GREŠKA - prikazuje se samo ako postoji nakon submit-a
        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFEEBEE)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = error ?: "",
                        color = Color(0xFFD32F2F),
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = "💡 Fotografija se koristi za verifikaciju profila i poboljšanje korisničkog iskustva",
            fontSize = 11.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            textAlign = TextAlign.Center,
            lineHeight = 16.sp
        )

        // DUGME - omogućeno samo kad je forma kompletna
        Button(
            onClick = {
                viewModel.submitAcademicDetails(
                    onSuccess = {
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Login) { inclusive = true }
                        }
                    }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PurplePrimary,
                disabledContainerColor = Color(0xFFE0E0E0)
            ),
            enabled = !loading && isFormComplete
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Registruj se",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isFormComplete) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Pomoćni tekst koji objašnjava zašto je dugme disabled
        if (!isFormComplete && !loading) {
            Text(
                text = "Popunite sva polja da biste nastavili",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 8.dp),
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "* Obavezna polja",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 12.dp),
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        )

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun ImagePickerSection(
    selectedImageUri: Uri?,
    onImageSelected: (Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }

    val cameraImageUri = remember { mutableStateOf<Uri?>(null) }

    fun createImageFile(context: Context): Uri {
        val timeStamp = System.currentTimeMillis()
        val imageFile = File(context.cacheDir, "camera_${timeStamp}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        onImageSelected(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            onImageSelected(cameraImageUri.value)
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
                            modifier = Modifier.size(20.dp)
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
                            modifier = Modifier.size(20.dp)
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

    if (showPermissionDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDeniedDialog = false },
            title = { Text("Dozvola odbijena") },
            text = { Text("Aplikacija nema dozvolu za pristup kameri. Molimo omogućite dozvolu u podešavanjima.") },
            confirmButton = {
                TextButton(onClick = { showPermissionDeniedDialog = false }) {
                    Text("U redu")
                }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Profilna slika *",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            modifier = Modifier
                .size(200.dp)
                .clickable { showImageSourceDialog = true },
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (selectedImageUri != null) Color.Transparent else Color(0xFFF5F5F5)
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (selectedImageUri != null) {
                    Image(
                        painter = rememberAsyncImagePainter(selectedImageUri),
                        contentDescription = "Odabrana slika",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    IconButton(
                        onClick = { onImageSelected(null) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Ukloni sliku",
                                tint = Color.Red,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = "Dodaj fotografiju",
                            modifier = Modifier.size(56.dp),
                            tint = PurplePrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Dodaj fotografiju",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PurplePrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Kamera ili Galerija",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}