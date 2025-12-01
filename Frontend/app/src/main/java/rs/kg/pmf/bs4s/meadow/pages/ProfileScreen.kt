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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import rs.kg.pmf.bs4s.meadow.models.ProfileViewModel
import rs.kg.pmf.bs4s.meadow.profileViewModelFactory
import rs.kg.pmf.bs4s.meadow.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, profile: UserProfile, onInterestsClick: () -> Unit, viewModel: ProfileViewModel = viewModel(factory = profileViewModelFactory),) {

    val userProfile by viewModel.userProfile.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Moj Profil") })
        }
    ) { paddingValues ->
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

                Image(
                    painter = rememberAsyncImagePainter(profile.avatarUrl),
                    contentDescription = "Profilna slika",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                )
                if (isLoading) {
                    CircularProgressIndicator()
                } else if (userProfile != null) {
                    Column {
                        Text(userProfile!!.firstName, style = MaterialTheme.typography.headlineMedium)
                    }
                } else {
                    Text("Greška pri učitavanju profila.")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = profile.imePrezime,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = profile.titula,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray
                )
                Text(
                    text = profile.grad,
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
                    chips = profile.akademskaInteresovanja,
                    textColor = Color.White,
                    color = PurplePrimary
                )

                Spacer(modifier = Modifier.height(24.dp))

                InterestsBlock(
                    title = "Hobi interesovanja",
                    chips = profile.hobiInteresovanja,
                    textColor = Black,
                    color = Yellow
                )
            }

            Button(
                onClick = { /* TODO: Navigacija ka izmenama */ },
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