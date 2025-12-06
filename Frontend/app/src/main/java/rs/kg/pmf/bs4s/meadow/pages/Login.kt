package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import rs.kg.pmf.bs4s.meadow.ui.theme.OffWhite
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.R

@Composable
fun Login(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val performLogin: () -> Unit = {
        // TODO backend
        println("Podaci spremni za slanje na backend: Email=$email, Lozinka=$password")
    }

    Scaffold(
        containerColor = OffWhite
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(48.dp))

            // Logo
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Meadow Logo",
                modifier = Modifier.size(180.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Forma za Prijavu
            Text(
                text = "Prijava",
                style = MaterialTheme.typography.headlineMedium,
                color = Black,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Molimo unesite Vaše akademske podatke.",
                style = MaterialTheme.typography.bodyLarge,
                color = Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            // Polje za Akademski email
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Akademski email") },
                placeholder = { Text("akademskimejl@primer.ac.rs") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Polje za Lozinku
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Lozinka") },
                placeholder = { Text("••••••••") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Dugme "Prijavite se"
            Button(
                onClick = performLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary,
                    contentColor = OffWhite
                )
            ) {
                Text("Prijavite se", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Nemate nalog? ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Black
                )
                Text(
                    text = "Registrujte se",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PurplePrimary,
                    modifier = Modifier.clickable {
                        navController.navigate(Routes.Registration)
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
        Button(onClick = {
            navController.navigate(Routes.Home)
        }) {
            Text("idi na Home")
        }
    }
}