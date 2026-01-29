package rs.kg.pmf.bs4s.meadow.pages

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.models.ResetPasswordRequestDto
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.OffWhite
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.config.Routes

private const val TAG = "RESET_PASSWORD"

@Composable
fun ResetPasswordScreen(
    token: String,
    navController: NavController,
    onSuccess: () -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var validationErrors by remember { mutableStateOf<List<String>>(emptyList()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(token) {
        Log.d(TAG, " ResetPasswordScreen launched with token")
        Log.d(TAG, "  Token length: ${token.length}")
        Log.d(TAG, "  Token preview: ${token.take(20)}...")
    }

    // Validacija šifre u realnom vremenu
    LaunchedEffect(newPassword) {
        validationErrors = validatePassword(newPassword)
    }

    Scaffold(containerColor = OffWhite) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Postavite novu lozinku",
                style = MaterialTheme.typography.headlineMedium,
                color = Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Unesite novu lozinku za vaš nalog.",
                style = MaterialTheme.typography.bodyLarge,
                color = Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Nova lozinka
            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    errorMessage = null
                },
                label = { Text("Nova lozinka") },
                placeholder = { Text("Unesite novu lozinku") },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (passwordVisible) "Sakrij lozinku" else "Prikaži lozinku"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                ),
                isError = validationErrors.isNotEmpty() && newPassword.isNotEmpty()
            )

            // Prikaz validacionih grešaka
            if (newPassword.isNotEmpty() && validationErrors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFEBEE)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Lozinka mora sadržati (8-20 karaktera):",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC62828)
                        )
                        validationErrors.forEach { error ->
                            Text(
                                text = "• $error",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC62828),
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                            )
                        }
                    }
                }
            }

            // Indikator jačine lozinke
            if (newPassword.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                PasswordStrengthIndicator(password = newPassword)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Potvrda lozinke
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMessage = null
                },
                label = { Text("Potvrdite lozinku") },
                placeholder = { Text("Ponovite novu lozinku") },
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (confirmPasswordVisible) "Sakrij lozinku" else "Prikaži lozinku"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Black,
                    cursorColor = PurplePrimary,
                    focusedLabelColor = PurplePrimary
                ),
                isError = confirmPassword.isNotEmpty() && newPassword != confirmPassword
            )

            if (confirmPassword.isNotEmpty() && newPassword != confirmPassword) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "⚠️ Lozinke se ne podudaraju",
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    Log.d(TAG, "🔘 Reset password button clicked")

                    // Validacija
                    if (newPassword.isEmpty()) {
                        errorMessage = "Unesite lozinku"
                        Log.w(TAG, "⚠️ Validation failed: password empty")
                        return@Button
                    }

                    val passwordErrors = validatePassword(newPassword)
                    if (passwordErrors.isNotEmpty()) {
                        errorMessage = "Lozinka ne ispunjava sve uslove"
                        Log.w(TAG, "⚠️ Validation failed: ${passwordErrors.joinToString()}")
                        return@Button
                    }

                    if (newPassword != confirmPassword) {
                        errorMessage = "Lozinke se ne podudaraju"
                        Log.w(TAG, "⚠️ Validation failed: passwords don't match")
                        return@Button
                    }

                    isLoading = true
                    errorMessage = null

                    scope.launch {
                        try {
                            Log.d(TAG, "📤 Sending reset password request")
                            Log.d(TAG, "  Token: ${token.take(20)}...")

                            val request = ResetPasswordRequestDto(token, newPassword)

                            val response = withContext(Dispatchers.IO) {
                                RetrofitClient.serviceWithoutAuth.resetPassword(request)
                            }

                            Log.d(TAG, "📥 Response received: ${response.code()}")

                            if (response.isSuccessful) {
                                Log.d(TAG, "✅ Password reset successful")

                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context,
                                        "Lozinka uspešno promenjena!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                                onSuccess()
                            } else {
                                val errorBody = response.errorBody()?.string()
                                Log.e(TAG, "❌ Reset failed - Code: ${response.code()}")
                                Log.e(TAG, "  Error body: $errorBody")

                                errorMessage = when (response.code()) {
                                    400 -> "Token je neispravan ili je istekao"
                                    404 -> "Token nije pronađen"
                                    else -> "Greška: ${response.code()}"
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Exception during reset", e)
                            errorMessage = "Došlo je do greške na mreži: ${e.message}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading && newPassword.isNotEmpty() &&
                        confirmPassword.isNotEmpty() &&
                        newPassword == confirmPassword &&
                        validatePassword(newPassword).isEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary,
                    contentColor = OffWhite
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = OffWhite
                    )
                } else {
                    Text("PROMENI LOZINKU")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = {
                    Log.d(TAG, "⬅️ Back to login clicked")
                    navController.navigate(Routes.Login) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            ) {
                Text("Nazad na prijavu", color = PurplePrimary)
            }
        }
    }
}


fun validatePassword(password: String): List<String> {
    val errors = mutableListOf<String>()

    if (password.length < 8) {
        errors.add("Najmanje 8 karaktera")
    }
    if (password.length > 20) {
        errors.add("Najviše 20 karaktera")
    }
    if (!password.any { it.isUpperCase() }) {
        errors.add("Najmanje jedno veliko slovo")
    }
    if (!password.any { it.isLowerCase() }) {
        errors.add("Najmanje jedno malo slovo")
    }
    if (!password.any { it.isDigit() }) {
        errors.add("Najmanje jedan broj")
    }

    return errors
}

@Composable
fun PasswordStrengthIndicator(password: String) {
    val strength = calculatePasswordStrength(password)
    val (color, text) = when (strength) {
        0 -> Color(0xFFC62828) to "Veoma slaba"
        1 -> Color(0xFFE65100) to "Slaba"
        2 -> Color(0xFFF57C00) to "Srednja"
        3 -> Color(0xFF558B2F) to "Jaka"
        else -> Color(0xFF2E7D32) to "Veoma jaka"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Jačina lozinke:",
                style = MaterialTheme.typography.bodySmall,
                color = Black
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = (strength + 1) / 5f,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = Color.LightGray
        )
    }
}

fun calculatePasswordStrength(password: String): Int {
    var strength = 0

    // Dužina
    if (password.length >= 8) strength++
    if (password.length >= 12) strength++

    // Mešavina velikih i malih slova
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) strength++

    // Brojevi
    if (password.any { it.isDigit() }) strength++

    // Bonus za dužinu blizu maksimuma
    if (password.length >= 16) strength++

    return strength.coerceIn(0, 4)
}