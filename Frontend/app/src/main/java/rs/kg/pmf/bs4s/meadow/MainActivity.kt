package rs.kg.pmf.bs4s.meadow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.ui.theme.MeadowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val navController= rememberNavController()
            NavHost(navController=navController, startDestination = Routes.Login,builder={
                composable(Routes.Registration){
                    Registration(navController)
                }
                composable(Routes.Login){
                    Login(navController)
                }
                composable (Routes.Verification){
                    Verification(navController)
                }
            })
        }
    }
}
