package rs.kg.pmf.bs4s.meadow.pages

import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import rs.kg.pmf.bs4s.meadow.config.AcademicEmailDomains
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
@Composable
fun RegistrationScreen(
    navController: NavController,
    viewModel: RegistrationViewModel
) {
    val focusManager = LocalFocusManager.current

    val loading by viewModel.loading
    val error by viewModel.error
    val success by viewModel.success

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 32.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { focusManager.clearFocus() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(Modifier.height(80.dp))

        Text(
            text = "Registracija",
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
            color = Color.Black
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Molimo unesite vaše akademske\npodatke.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(0.7f)
        )

        Spacer(Modifier.height(48.dp))


        Text(
            text = "Akademski email",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = viewModel.email,
            onValueChange = {
                viewModel.email = it
                emailError = null
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            placeholder = { Text("akademski.email@univerzitet.rs") },
            singleLine = true,
            isError = emailError != null
        )
        if (emailError != null) Text(emailError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(start = 4.dp))

        Spacer(Modifier.height(16.dp))

        var isPasswordVisible by remember { mutableStateOf(false) }

        Text(
            text = "Lozinka",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = viewModel.password,
            onValueChange = {
                viewModel.password = it
                passwordError = null
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            placeholder = { Text("******") },
            singleLine = true,
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(imageVector = image, contentDescription = "Toggle password visibility")
                }
            },
            isError = passwordError != null
        )
        if (passwordError != null) Text(passwordError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(start = 4.dp))

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {
                focusManager.clearFocus()

                emailError = when {
                    viewModel.email.isBlank() -> "Unesite email"
                    !isAcademicEmail(viewModel.email) -> "Email mora biti akademskog domena (.ac.rs / .edu.rs)"
                    else -> null
                }

                passwordError = when {
                    viewModel.password.isBlank() -> "Unesite lozinku"
                    viewModel.password.length <= 3 -> "Lozinka mora biti duža od 3 karaktera"
                    else -> null
                }

                if (emailError == null && passwordError == null) {
                    viewModel.registerUser()
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Text("Pošalji verifikacioni link", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))

        if (loading) Text("Loading...")
        error?.let { Text("Greška: $it", color = Color.Red) }

        if (success != null) {
            LaunchedEffect(success) {
                navController.navigate(Routes.Verification)
            }
        }

        Spacer(Modifier.height(24.dp))

        val loginAnnotated = buildAnnotatedString {
            append("Već imate nalog? ")
            pushStringAnnotation(tag = "LOGIN", annotation = "login")
            withStyle(style = SpanStyle(color = PurplePrimary, textDecoration = TextDecoration.Underline)) {
                append("Prijavite se")
            }
            pop()
        }

        ClickableText(
            text = loginAnnotated,
            style = MaterialTheme.typography.bodyLarge.copy(color = Color.Black),
            onClick = { offset ->
                val annotations = loginAnnotated.getStringAnnotations(tag = "LOGIN", start = offset, end = offset)
                if (annotations.isNotEmpty()) navController.navigate(Routes.Login)
            }
        )
        Button(onClick = {
            navController.navigate(Routes.AcademicDetails)
        }) {
            Text("idi na Home")
        }
    }
}

fun isAcademicEmail(email: String): Boolean {
    val parts = email.lowercase().trim().split("@")
    if (parts.size != 2) return false
    val domain = parts[1]
    return AcademicEmailDomains.list.any { domain == it || domain.endsWith(".$it") }
}

