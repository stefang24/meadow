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
import rs.kg.pmf.bs4s.meadow.Views.RegistrationViewModel
import rs.kg.pmf.bs4s.meadow.models.VerifyRequestDto
import rs.kg.pmf.bs4s.meadow.models.TokenResponseDto
import rs.kg.pmf.bs4s.meadow.pages.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import MainScreen

//const val BASE_URL = "http://10.0.2.2:5000/" Za Docker kada se koristi Emulator

import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory


const val BASE_URL = "http://softeng.pmf.kg.ac.rs:10026/"
const val BASE_IMAGE_URL = "http://softeng.pmf.kg.ac.rs:10026"

//const val BASE_URL = "http://10.0.2.2:5051/"
//const val BASE_IMAGE_URL = "http://10.0.2.2:5051"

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
private const val TAG = "VERIFY_FLOW"
val ApiViewModelFactory = ApiViewModelFactory(apiService)
class MainActivity : ComponentActivity() {

    private var tokenToExchangeState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        val prefsManager = SharedPreferencesManager(this)

        val registrationFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RegistrationViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return RegistrationViewModel(prefsManager) as T
                }
                throw IllegalArgumentException()
            }
        }

        val academicFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AcademicDetailsViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return AcademicDetailsViewModel(academicService,prefsManager) as T
                }
                throw IllegalArgumentException()
            }
        }

        val registrationViewModel =
            ViewModelProvider(this, registrationFactory).get(RegistrationViewModel::class.java)

        val academicViewModel =
            ViewModelProvider(this, academicFactory).get(AcademicDetailsViewModel::class.java)

        enableEdgeToEdge()

        val initialToken = extractTokenFromIntent(intent)
        tokenToExchangeState.value = initialToken

        setContent {
            val navController = rememberNavController()
            val tokenToExchange by tokenToExchangeState

            val startDestination = when {
                tokenToExchange != null -> Routes.Verification
                prefsManager.getJwtToken() != null -> Routes.AcademicDetails
                else -> Routes.Login
            }

            NavHost(navController = navController, startDestination = startDestination) {
                composable(Routes.Home) {
                    MainScreen(searchViewModelFactory = searchViewModelFactory)
                }

                composable(Routes.Registration) {
                    RegistrationScreen(navController, registrationViewModel)
                }

                composable(Routes.Login) {
                    val loginFactory = LoginViewModelFactory(prefsManager)
                    val loginViewModel: LoginViewModel = viewModel(factory = loginFactory)
                    Login(navController = navController, viewModel = loginViewModel)
                }
                composable(Routes.Home){
                    MainScreen(searchViewModelFactory = searchViewModelFactory)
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
                                navController.navigate(Routes.Login) {
                                    popUpTo(Routes.Login) { inclusive = true }
                                }
                            },
                            prefsManager = prefsManager
                        )
                    } else {
                        Verification(navController)
                    }
                }

                composable(Routes.AcademicDetails) {
                    AcademicDetailsScreen(navController, academicViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        val token = extractTokenFromIntent(intent)
        tokenToExchangeState.value = token
    }

    private fun extractTokenFromIntent(intent: Intent?): String? {
        val data: Uri? = intent?.data
        if (data == null) {
            return intent?.getStringExtra("token")
        }

        val queryToken = data.getQueryParameter("token")
        if (!queryToken.isNullOrEmpty()) return queryToken

        val fragment = data.fragment
        if (!fragment.isNullOrEmpty()) {
            val fragParams = fragment.split("&").mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val fragToken = fragParams["token"] ?: fragParams["jwt"] ?: fragParams["access_token"]
            if (!fragToken.isNullOrEmpty()) return fragToken
        }

        return null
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
                Log.d(TAG, "➡️ Exchange započet")
                Log.d(TAG, "📨 Verification token: $token")

                val body = VerifyRequestDto(token)

                val result: TokenResponseDto = withContext(Dispatchers.IO) {
                    userService.exchangeVerificationToken(body)
                }

                Log.d(TAG, "✅ Exchange response primljen")
                Log.d(TAG, "🔐 JWT token: ${result.jwtToken}")
                Log.d(TAG, "♻️ Refresh token: ${result.refreshToken}")

                if (!result.jwtToken.isNullOrEmpty() && !result.refreshToken.isNullOrEmpty()) {
                    prefsManager.saveJwtToken(result.jwtToken)
                    prefsManager.saveRefreshToken(result.refreshToken)

                    Log.d(TAG, "💾 Tokeni sačuvani u SharedPreferences")
                } else {
                    Log.e(TAG, "❌ Tokeni su NULL ili prazni")
                    onExchangeFailed()
                    return@LaunchedEffect
                }

                onExchangeSuccess()

            } catch (e: Exception) {
                Log.e(TAG, "🔥 Greška tokom exchange-a", e)
                onExchangeFailed()
            }
        }

    }
}

