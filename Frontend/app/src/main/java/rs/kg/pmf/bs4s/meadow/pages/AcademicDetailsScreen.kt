package rs.kg.pmf.bs4s.meadow.pages

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.Views.AcademicDetailsViewModel
import rs.kg.pmf.bs4s.meadow.ui.components.SearchableDropdown
import rs.kg.pmf.bs4s.meadow.ui.components.SimpleDropdown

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

    var selectedImageUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedImageUri = uri
    }

    val cities = listOf("Beograd", "Novi Sad", "Kragujevac", "Niš", "Subotica")
    val studyLevels = listOf("Osnovne", "Master", "Doktorske")
    val studyYears = listOf("1", "2", "3", "4")
    val genders = listOf("Muški", "Ženski", "Drugo")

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

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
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
            label = "Program *",
            placeholder = selectedFac?.let { "Odaberite program" } ?: "Prvo odaberite fakultet",
            items = programs,
            selectedItem = selectedProg,
            isLoading = loadingProg,
            itemLabel = { it.name },
            onItemSelected = viewModel::selectProgram
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = Color(0xFFE0E0E0)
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
            placeholder = "Odaberite nivo studija",
            items = studyLevels,
            selectedItem = viewModel.selectedLevel.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedLevel.value = it }
        )

        SimpleDropdown(
            label = "Godina studija *",
            placeholder = "Odaberite godinu",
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

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = Color(0xFFE0E0E0)
        )

        Text(
            text = "Profilna fotografija",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color(0xFF1F1F1F),
            modifier = Modifier
                .padding(bottom = 8.dp)
                .fillMaxWidth()
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clickable {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF5F5F5)
            ),
            border = CardDefaults.outlinedCardBorder()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (selectedImageUri != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = rememberAsyncImagePainter(selectedImageUri),
                            contentDescription = "Odabrana fotografija",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )

                        IconButton(
                            onClick = { selectedImageUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Ukloni fotografiju",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Upload fotografije",
                            tint = Color.Gray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Klikni za otpremanje",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "JPG, PNG ili JPEG (Max 5MB)",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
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

        Button(
            onClick = { viewModel.submitAcademicDetails() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PurplePrimary,
                disabledContainerColor = Color(0xFFE0E0E0)
            ),
            enabled = !loading && viewModel.isFormValid()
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
                    if (viewModel.isFormValid()) {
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

        Text(
            text = "* Obavezna polja",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 12.dp),
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        )

        Spacer(Modifier.height(16.dp))

        if (false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.obrisijwt() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Obriši JWT", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.testJwtCall() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Test JWT", fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}