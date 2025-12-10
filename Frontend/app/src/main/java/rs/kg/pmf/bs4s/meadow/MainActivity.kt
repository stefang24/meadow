package rs.kg.pmf.bs4s.meadow

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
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
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel
import rs.kg.pmf.bs4s.meadow.pages.*

const val BASE_URL = "http://192.168.0.26:5051/"

val retrofit: Retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val userService: UserService = retrofit.create(UserService::class.java)
val academicService: AcademicService = retrofit.create(AcademicService::class.java)

class MainActivity : ComponentActivity() {

    private val APP_SCHEME = "meadowapp"
    private var deepLinkRoute by mutableStateOf<String?>(null)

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

        enableEdgeToEdge()

        parseDeepLink(intent)

        setContent {
            val navController = rememberNavController()

            LaunchedEffect(deepLinkRoute) {
                deepLinkRoute?.let { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                    deepLinkRoute = null
                }
            }

            NavHost(navController = navController, startDestination = Routes.Login) {
                composable(Routes.Registration) { RegistrationScreen(navController, registrationViewModel) }
                composable(Routes.Login) { Login(navController) }
                composable(Routes.Verification) { Verification(navController) }
                composable(Routes.AcademicDetails) { AcademicDetailsScreen(navController, academicViewModel) }
            }
        }
    }

    private fun parseDeepLink(intent: Intent?) {
        val data: Uri? = intent?.data
        if (data != null && data.scheme == APP_SCHEME) {
            val first = data.pathSegments.getOrNull(0)
            deepLinkRoute = when {
                first == "success" -> Routes.AcademicDetails
                first == "failed" -> Routes.Login
                data.host == "verify" && data.pathSegments.getOrNull(0) == "success" -> Routes.AcademicDetails
                else -> null
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)
    }
}
