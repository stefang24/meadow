package rs.kg.pmf.bs4s.meadow

import ApiService
import InterestSelectionScreen
import MainScreen
import RegistrationViewModel
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.pages.ProfileScreen
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.Views.ApiViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.RegistrationScreen
import rs.kg.pmf.bs4s.meadow.pages.Verification

const val BASE_URL = "http://10.0.2.2:5051/"
val retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val apiService: ApiService = retrofit.create(ApiService::class.java)

val ApiViewModelFactory = ApiViewModelFactory(apiService)
val registrationViewModelFactory=RegistrationViewModel(userService)
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            val navController= rememberNavController()
            NavHost(navController=navController, startDestination = Routes.Login,builder={
                composable(Routes.Registration){
                    RegistrationScreen(navController,registrationViewModelFactory)
                }
                composable(Routes.Login){
                    Login(navController)
                }

                composable(Routes.Profil){
                    ProfileScreen(navController, onInterestsClick = {
                        navController.navigate(Routes.Interests)
                    })
                }
                composable(Routes.Home){
                    MainScreen()
                }
                composable(Routes.Interests){
                    InterestSelectionScreen(onBack = { navController.popBackStack() })
                }
                composable (Routes.Verification){
                    Verification(navController)
                }            })
        }
    }
}
