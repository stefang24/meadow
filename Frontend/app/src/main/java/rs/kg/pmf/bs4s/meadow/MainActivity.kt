package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import rs.kg.pmf.bs4s.meadow.pages.ForgotPassword
import rs.kg.pmf.bs4s.meadow.pages.ResetPasswordScreen
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.pages.ProfileScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.SearchService
import rs.kg.pmf.bs4s.meadow.Services.UserSearchApi
import rs.kg.pmf.bs4s.meadow.config.Routes
//import rs.kg.pmf.bs4s.meadow.Views.ProfileViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.Views.AcademicDetailsViewModel
import rs.kg.pmf.bs4s.meadow.Views.ApiViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.RegistrationScreen
import rs.kg.pmf.bs4s.meadow.pages.Verification
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel
import rs.kg.pmf.bs4s.meadow.models.VerifyRequestDto
import rs.kg.pmf.bs4s.meadow.models.TokenResponseDto
import rs.kg.pmf.bs4s.meadow.pages.*
import androidx.compose.ui.Modifier
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import MainScreen

//const val BASE_URL = "http://10.0.2.2:5000/" Za Docker kada se koristi Emulator
const val BASE_URL = "http://192.168.0.26:5051/"

val retrofit: Retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val userService: UserService = retrofit.create(UserService::class.java)
val userSearchApi: UserSearchApi = retrofit.create(UserSearchApi::class.java)
val lookupApi: LookupApi = retrofit.create(LookupApi::class.java)

val searchService: SearchService = SearchService(userSearchApi, lookupApi)

val searchViewModelFactory = SearchViewModelFactory(searchService)
val academicService: AcademicService = retrofit.create(AcademicService::class.java)
val apiService: ApiService = retrofit.create(ApiService::class.java)

private const val TAG = "MEADOW_LOG"

class MainActivity : ComponentActivity() {

    // Drzimo stanja za tokene
    private var tokenToExchangeState = mutableStateOf<String?>(null)
    private var resetTokenState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        val prefsManager = SharedPreferencesManager(this)

        // Factory za ViewModele
        val registrationFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RegistrationViewModel(prefsManager) as T
            }
        }
        val academicFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AcademicDetailsViewModel(academicService, prefsManager) as T
            }
        }

        val registrationViewModel = ViewModelProvider(this, registrationFactory).get(RegistrationViewModel::class.java)
        val academicViewModel = ViewModelProvider(this, academicFactory).get(AcademicDetailsViewModel::class.java)

        enableEdgeToEdge()

        // PROVERA DEEP LINKA PRI POKRETANJU
        handleDeepLink(intent)

        setContent {
            val navController = rememberNavController()

            // Određujemo odakle aplikacija krece
            val startDestination = when {
                tokenToExchangeState.value != null -> Routes.Verification
                resetTokenState.value != null -> Routes.ResetPassword
                prefsManager.getJwtToken() != null -> Routes.AcademicDetails
                else -> Routes.Login
            }

            NavHost(navController = navController, startDestination = startDestination) {
                composable(Routes.Registration) { RegistrationScreen(navController, registrationViewModel) }
                composable(Routes.Login) { Login(navController) }
                composable(Routes.ForgotPassword) { ForgotPassword(navController) }

                // NOVO: Ekran za Reset Lozinke
                composable(Routes.ResetPassword) {
                    val token = resetTokenState.value
                    if (token != null) {
                        ResetPasswordScreen(
                            token = token,
                            navController = navController,
                            onSuccess = {
                                resetTokenState.value = null
                                navController.navigate(Routes.Login)
                            }
                        )
                    }
                }
                composable(Routes.Home){
                    MainScreen(searchViewModelFactory = searchViewModelFactory)
                }
                

                composable(Routes.Profil) {
                    ProfileScreen(navController, onInterestsClick = { navController.navigate(Routes.Interests) })
                }

                composable(Routes.Verification) {
                    val token = tokenToExchangeState.value
                    if (!token.isNullOrEmpty()) {
                        VerificationExchangeScreen(
                            token = token,
                            onExchangeSuccess = {
                                tokenToExchangeState.value = null
                                navController.navigate(Routes.AcademicDetails) {
                                    popUpTo(Routes.Login) { inclusive = true }
                                }
                            },
                            onExchangeFailed = {
                                tokenToExchangeState.value = null
                                navController.navigate(Routes.Login)
                            },
                            prefsManager = prefsManager
                        )
                    } else {
                        Verification(navController)
                    }
                }

                composable(Routes.AcademicDetails) { AcademicDetailsScreen(navController, academicViewModel) }
                composable(Routes.Home) { MainScreen() }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val data: Uri? = intent?.data
        if (data == null) return

        val token = data.getQueryParameter("token")
        val path = data.path ?: ""

        Log.d(TAG, "Putanja: $path, Token: $token")

        if (!token.isNullOrEmpty()) {
            if (path.contains("reset-password")) {
                resetTokenState.value = token
            } else if (path.contains("verify") || path.contains("api/user/verify")) {
                tokenToExchangeState.value = token
            }
        }
    }

    @Composable
    private fun VerificationExchangeScreen(
        token: String,
        onExchangeSuccess: () -> Unit,
        onExchangeFailed: () -> Unit,
        prefsManager: SharedPreferencesManager
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        LaunchedEffect(token) {
            try {
                val body = VerifyRequestDto(token)
                val result: TokenResponseDto = withContext(Dispatchers.IO) {
                    userService.exchangeVerificationToken(body)
                }

                if (!result.jwtToken.isNullOrEmpty() && !result.refreshToken.isNullOrEmpty()) {
                    prefsManager.saveJwtToken(result.jwtToken)
                    prefsManager.saveRefreshToken(result.refreshToken)
                    onExchangeSuccess()
                } else {
                    onExchangeFailed()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Greška u exchange-u", e)
                onExchangeFailed()
            }
        }
    }
}