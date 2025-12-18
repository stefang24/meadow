package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.Views.AcademicDetailsViewModel
import rs.kg.pmf.bs4s.meadow.ui.components.SearchableDropdown
import rs.kg.pmf.bs4s.meadow.ui.components.SimpleDropdown
import androidx.compose.foundation.layout.systemBarsPadding

@Composable
fun AcademicDetailsScreen(
    navController: NavController,
    viewModel: AcademicDetailsViewModel
) {
    val universities by viewModel.filteredUniversities.collectAsState(initial = emptyList())
    val selectedUni by viewModel.selectedUniversity // University?

    val faculties by viewModel.faculties.collectAsState(initial = emptyList())
    val selectedFac by viewModel.selectedFaculty // Faculty?
    val loadingFac by viewModel.isLoadingFaculties // Boolean

    val programs by viewModel.programs.collectAsState(initial = emptyList())
    val selectedProg by viewModel.selectedProgram // Program?
    val loadingProg by viewModel.isLoadingPrograms // Boolean

    val loading by viewModel.loading // Boolean (delagate)
    val error by viewModel.error // String?

    val cities = listOf("Beograd", "Novi Sad", "Kragujevac")
    val studyLevels = listOf("Osnovne", "Master", "Doktorske")
    val studyYears = listOf("1", "2", "3", "4", "5")
    val genders = listOf("Muški", "Ženski")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))

        Text(
            text = "Akademski Podaci",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.Black,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        )

        SearchableDropdown(
            label = "Univerzitet",
            placeholder = "Odaberite univerzitet",
            items = universities,
            selectedItem = selectedUni,
            onQueryChange = viewModel::onUniversityQueryChanged,
            onItemSelect = viewModel::selectUniversity
        )

        SimpleDropdown(
            label = "Fakultet",
            placeholder = selectedUni?.let { "Odaberite fakultet" } ?: "Prvo odaberite univerzitet",
            items = faculties,
            selectedItem = selectedFac,
            isLoading = loadingFac,
            itemLabel = { it.name },
            onItemSelected = viewModel::selectFaculty
        )

        SimpleDropdown(
            label = "Program",
            placeholder = selectedFac?.let { "Odaberite program" } ?: "Prvo odaberite fakultet",
            items = programs,
            selectedItem = selectedProg,
            isLoading = loadingProg,
            itemLabel = { it.name },
            onItemSelected = viewModel::selectProgram
        )

        SimpleDropdown(
            label = "Grad",
            placeholder = "Odaberite grad",
            items = cities,
            selectedItem = viewModel.selectedCity.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedCity.value = it }
        )

        SimpleDropdown(
            label = "Nivo studija",
            placeholder = "Odaberite nivo studija",
            items = studyLevels,
            selectedItem = viewModel.selectedLevel.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedLevel.value = it }
        )

        SimpleDropdown(
            label = "Godina studija",
            placeholder = "Odaberite godinu",
            items = studyYears,
            selectedItem = viewModel.selectedYear.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedYear.value = it }
        )

        SimpleDropdown(
            label = "Pol",
            placeholder = "Odaberite pol",
            items = genders,
            selectedItem = viewModel.selectedGender.value,
            itemLabel = { it },
            onItemSelected = { viewModel.selectedGender.value = it }
        )

        Text(
            text = "Profilna fotografija",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .padding(top = 8.dp, bottom = 4.dp)
                .fillMaxWidth()
                .align(Alignment.Start)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                .clickable { /* Logika za otvaranje galerije */ },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Upload",
                    tint = Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Klikni za otpremanje", color = Color.Gray, fontSize = 12.sp)
            }
        }
        Text(
            text = "Napomena: Neki podaci sa fotografije mogu se koristiti za osnovnu proveru CV-ja.",
            fontSize = 10.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            textAlign = TextAlign.Center
        )

        error?.let {
            Text(it, color = Color.Red, modifier = Modifier.padding(bottom = 8.dp))
        }

        Button(
            onClick = { viewModel.submitAcademicDetails() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
            enabled = !loading
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text("Registruj se", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Button(
            onClick = {viewModel.obrisijwt()}
        ) {
            Text("obrisi jwt ")
        }
        Button(
            onClick = {viewModel.testJwtCall()}
        ) {
            Text("Testiraj jwt ")
        }
        Spacer(Modifier.height(32.dp))
    }
}
