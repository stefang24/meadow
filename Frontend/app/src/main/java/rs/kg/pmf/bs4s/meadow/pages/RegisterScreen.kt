package rs.kg.pmf.bs4s.meadow.pages

import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.AcademicEmailDomains
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.ui.theme.OffWhite

@Composable
fun RegistrationScreen(
    navController: NavController,
    viewModel: RegistrationViewModel
) {
    val focusManager = LocalFocusManager.current

    val loading by viewModel.loading
    val error by viewModel.error
    val success by viewModel.success
    val shouldNavigateToLogin by viewModel.shouldNavigateToLogin

    val scrollState = rememberScrollState()

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isPasswordVisible by remember { mutableStateOf(false) }

    // AlertDialog za navigaciju na login
    if (shouldNavigateToLogin) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissLoginDialog() },
            title = {
                Text(
                    "Nalog već postoji",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    "Ovaj email je već registrovan i verifikovan. Želite li da se prijavite?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissLoginDialog()
                        navController.navigate(Routes.Login) {
                            popUpTo(Routes.Registration) {
                                inclusive = true
                            }
                        }
                    }
                ) {
                    Text("Prijavi se", color = PurplePrimary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissLoginDialog() }
                ) {
                    Text("Otkaži", color = Color.Gray)
                }
            }
        )
    }

    Scaffold(
        containerColor = OffWhite
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp)
                .imePadding()
                .verticalScroll(scrollState)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { focusManager.clearFocus() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Meadow Logo",
                modifier = Modifier.size(180.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Registracija",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Molimo unesite Vaše akademske podatke.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            OutlinedTextField(
                value = viewModel.email,
                onValueChange = {
                    viewModel.email = it
                    emailError = null
                },
                label = { Text("Akademski email") },
                placeholder = { Text("akademski.email@univerzitet.rs") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Color.Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                ),
                isError = emailError != null
            )
            if (emailError != null) {
                Text(
                    text = emailError!!,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = viewModel.password,
                onValueChange = {
                    viewModel.password = it
                    passwordError = null
                },
                label = { Text("Lozinka") },
                placeholder = { Text("••••••••") },
                singleLine = true,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Color.Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                ),
                isError = passwordError != null
            )
            if (passwordError != null) {
                Text(
                    text = passwordError!!,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (loading) {
                Text(
                    text = "Šalje se...",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp)
                )
            }

            error?.let {
                Text(
                    text = it,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp)
                )
            }

            if (success != null) {
                LaunchedEffect(success) {
                    navController.navigate(Routes.Verification)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()

                    // Email validacija (kao na backu)
                    emailError = when {
                        viewModel.email.isBlank() -> "Email je obavezan"
                        !viewModel.email.contains("@") -> "Email mora sadržati @"
                        !isValidEmailFormat(viewModel.email) -> "Nevažeći format email adrese"
                        !isAcademicEmail(viewModel.email) -> "Email mora biti akademskog domena (.ac.rs / .edu.rs)"
                        viewModel.email.length > 100 -> "Email ne sme biti duži od 100 karaktera"
                        else -> null
                    }

                    // Password validacija (kao na backu)
                    passwordError = when {
                        viewModel.password.isBlank() -> "Lozinka je obavezna"
                        viewModel.password.length < 6 -> "Lozinka mora imati najmanje 6 karaktera"
                        viewModel.password.length > 50 -> "Lozinka ne sme biti duža od 50 karaktera"
                        !hasUpperCase(viewModel.password) -> "Lozinka mora sadržati najmanje jedno veliko slovo"
                        !hasLowerCase(viewModel.password) -> "Lozinka mora sadržati najmanje jedno malo slovo"
                        !hasDigit(viewModel.password) -> "Lozinka mora sadržati najmanje jednu cifru"
                        else -> null
                    }

                    if (emailError == null && passwordError == null) {
                        viewModel.registerUser()
                    }
                },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary,
                    contentColor = OffWhite
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = OffWhite
                    )
                } else {
                    Text("Pošalji verifikacioni link", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Već imate nalog? ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Black
                )
                Text(
                    text = "Prijavite se",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PurplePrimary,
                    modifier = Modifier.clickable {
                        navController.navigate(Routes.Login)
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

// Email validacija
fun isValidEmailFormat(email: String): Boolean {
    val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    return emailRegex.matches(email.trim())
}

fun isAcademicEmail(email: String): Boolean {
    val parts = email.lowercase().trim().split("@")
    if (parts.size != 2) return false
    val domain = parts[1]
    return AcademicEmailDomains.list.any { domain == it || domain.endsWith(".$it") }
}

// Password validacije
fun hasUpperCase(password: String): Boolean {
    return password.any { it.isUpperCase() }
}

fun hasLowerCase(password: String): Boolean {
    return password.any { it.isLowerCase() }
}

fun hasDigit(password: String): Boolean {
    return password.any { it.isDigit() }
}