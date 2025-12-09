package rs.kg.pmf.bs4s.meadow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.Views.AcademicDetailsViewModel
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.models.UserProfile
import rs.kg.pmf.bs4s.meadow.pages.*
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel

const val BASE_URL = "http://10.0.2.2:5051/"

val retrofit: Retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val userService: UserService = retrofit.create(UserService::class.java)
val academicService: AcademicService = retrofit.create(AcademicService::class.java)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefsManager = SharedPreferencesManager(this)

        val registrationFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RegistrationViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return RegistrationViewModel(userService, prefsManager) as T
                }
                throw IllegalArgumentException()
            }
        }

        val academicFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AcademicDetailsViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return AcademicDetailsViewModel(academicService) as T
                }
                throw IllegalArgumentException()
            }
        }

        val registrationViewModel =
            ViewModelProvider(this, registrationFactory).get(RegistrationViewModel::class.java)

        val academicViewModel =
            ViewModelProvider(this, academicFactory).get(AcademicDetailsViewModel::class.java)

       // val profileViewModelFactory = ProfileViewModelFactory(userService)

        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()

            val sampleProfile = UserProfile(
                imePrezime = "Luka Milinkovic",
                titula = "Računarstvo i Informatika, III godina, Univerzitet u Beogradu",
                grad = "Beograd",
                avatarUrl = "https://i.pinimg.com/736x/25/78/61/25786134576ce0344893b33a051160b1.jpg",
                akademskaInteresovanja = listOf("AI", "ML"),
                hobiInteresovanja = listOf("Planinarenje", "Čitanje")
            )

            NavHost(navController = navController, startDestination = Routes.Login) {
                composable(Routes.Registration) {
                    RegistrationScreen(navController, registrationViewModel)
                }
                composable(Routes.Login) {
                    Login(navController)
                }
                composable(Routes.Verification) {
                    Verification(navController)
                }
                composable(Routes.AcademicDetails) {
                    AcademicDetailsScreen(navController, academicViewModel)
                }
            }
        }
    }
}
