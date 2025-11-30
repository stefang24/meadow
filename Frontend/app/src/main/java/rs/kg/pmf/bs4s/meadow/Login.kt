package rs.kg.pmf.bs4s.meadow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController

@Composable
fun Login(navController: NavController){
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Login"
        )
        Button(onClick = {
            navController.navigate(Routes.Registration)
        }) {
            Text("idi na register")
        }
        Button(onClick = {
            navController.navigate(Routes.Home)
        }) {
            Text("idi na Home")
        }
    }
}