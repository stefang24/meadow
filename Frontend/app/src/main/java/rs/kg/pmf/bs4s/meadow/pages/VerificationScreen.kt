package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import rs.kg.pmf.bs4s.meadow.config.Routes

@Composable
fun Verification(navController: NavController) {

    var countdown by remember { mutableStateOf(20L) }
    val isEnabled = countdown <= 0L

    LaunchedEffect(Unit) {
        while (countdown > 0 && isActive) {
            delay(1000L)
            countdown -= 1
        }
    }

    fun resendMailAndResetTimer() {
        println("Mail ponovo poslat!")
        countdown = 20L
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "Verifikacioni mail je poslat.",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Molimo Vas proverite vas mail-inbox.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.7f)
            )
            Spacer(modifier = Modifier.height(48.dp))

            if (!isEnabled) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Spacer(modifier = Modifier.height(48.dp))
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = ::resendMailAndResetTimer,
                enabled = isEnabled,
                modifier = Modifier.height(56.dp)
            ) {
                val buttonText = if (isEnabled) {
                    "Ponovo pošalji Mail"
                } else {
                    "Pošalji ponovo za (${countdown}s)"
                }
                Text(text = buttonText)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Pritisnite dugme tek ako niste dobili mail nakon par minuta.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(onClick = {
                navController.navigate(Routes.Home)
            }) {
                Text("idi na Home")
            }
        }
    }
}