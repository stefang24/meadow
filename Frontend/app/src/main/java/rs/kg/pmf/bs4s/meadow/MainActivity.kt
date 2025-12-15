package rs.kg.pmf.bs4s.meadow

import InterestSelectionScreen
import MainScreen
import RegistrationViewModel
import UserService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.models.UserProfile
import rs.kg.pmf.bs4s.meadow.pages.ProfileScreen
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.SearchService
import rs.kg.pmf.bs4s.meadow.Services.UserSearchApi
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.Views.ProfileViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.RegistrationScreen
import rs.kg.pmf.bs4s.meadow.pages.Verification

const val BASE_URL = "http://10.0.2.2:5051/"
val retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val userService: UserService = retrofit.create(UserService::class.java)
val userSearchApi: UserSearchApi = retrofit.create(UserSearchApi::class.java)
val lookupApi: LookupApi = retrofit.create(LookupApi::class.java)

val searchService: SearchService = SearchService(userSearchApi, lookupApi)

val searchViewModelFactory = SearchViewModelFactory(searchService)

val profileViewModelFactory = ProfileViewModelFactory(userService)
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
                val sampleProfile = UserProfile(
                    imePrezime = "Luka Milinkovic",
                    titula = "Računarstvo i Informatika, III godina, Univerzitet u Beogradu",
                    grad = "Beograd",
                    avatarUrl = "https://i.pinimg.com/736x/25/78/61/25786134576ce0344893b33a051160b1.jpg", // Placeholder
                    akademskaInteresovanja = listOf("AI", "ML"),
                    hobiInteresovanja = listOf("Planinarenje", "Čitanje")
                )
                composable(Routes.Profil){
                    ProfileScreen(navController, sampleProfile, onInterestsClick = {
                        navController.navigate(Routes.Interests)
                    })
                }
                composable(Routes.Home){
                    MainScreen(searchViewModelFactory = searchViewModelFactory)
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
