import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.models.UserProfile
import rs.kg.pmf.bs4s.meadow.pages.ProfileScreen
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.SearchScreen

const val TAG = "NavigationDebug"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(searchViewModelFactory: SearchViewModelFactory) {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val currentRoute = currentDestination?.route
    if (currentRoute != null) {
        Log.d(TAG, "Trenutna ruta: $currentRoute")
    }

    val sampleProfile = UserProfile(
        imePrezime = "Luka Milinkovic",
        titula = "Računarstvo i Informatika, III godina, Univerzitet u Beogradu",
        grad = "Beograd",
        avatarUrl = "https://i.pinimg.com/736x/25/78/61/25786134576ce0344893b33a051160b1.jpg",
        akademskaInteresovanja = listOf("AI", "ML"),
        hobiInteresovanja = listOf("Planinarenje", "Čitanje")
    )
    Scaffold(
        bottomBar = {
            BottomBar(navController = navController)
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Routes.Home,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Routes.Home) { HomeScreen() }
            composable(Routes.Search) {
                SearchScreen(
                    navController = navController,
                    factory = searchViewModelFactory
                )
            }
            composable("Destinations.INVITATIONS_ROUTE") { Text("Pozivnice Screen") }
            composable("Destinations.EVENTS_ROUTE") { Text("Događaji Screen") }
            composable(Routes.Interests) {
                InterestSelectionScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.Profil) {
                ProfileScreen(navController,sampleProfile, onInterestsClick = {
                    navController.navigate(Routes.Interests)
                })
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.meadow_logo),
            contentDescription = "Meadow Logo",
            modifier = Modifier
                .width(150.dp)
                .height(150.dp)
                .align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dobrodošli na home")
    }
}