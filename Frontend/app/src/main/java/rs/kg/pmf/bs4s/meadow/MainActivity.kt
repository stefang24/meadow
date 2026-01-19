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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi

import rs.kg.pmf.bs4s.meadow.pages.*
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtRequestDto
import android.util.Base64
import org.json.JSONObject
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.MeetingsViewModelFactory
import rs.kg.pmf.bs4s.meadow.repository.MeetingsRepository

//const val BASE_URL = "http://10.0.2.2:5000/" Za Docker kada se koristi Emulator

//const val BASE_URL = "http://softeng.pmf.kg.ac.rs:10026/"
//const val BASE_IMAGE_URL = "http://softeng.pmf.kg.ac.rs:10026"

const val BASE_URL = "http://192.168.1.11:5051/"
const val BASE_IMAGE_URL = "http://192.168.1.11:5051/"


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
val ApiViewModelFactory = ApiViewModelFactory(apiService)
val meetingsApi: MeetingsApi = retrofit.create(MeetingsApi::class.java)

val meetingsRepository = MeetingsRepository(meetingsApi)
val meetingsViewModelFactory = MeetingsViewModelFactory(meetingsRepository)


class MainActivity : ComponentActivity() {

    // Držimo stanja za tokene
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
//        val academicFactory = object : ViewModelProvider.Factory {
//            override fun <T : ViewModel> create(modelClass: Class<T>): T {
//                return AcademicDetailsViewModel(academicService, prefsManager) as T
//            }
//        }

        val registrationViewModel = ViewModelProvider(this, registrationFactory).get(RegistrationViewModel::class.java)
//        val academicViewModel = ViewModelProvider(this, academicFactory).get(AcademicDetailsViewModel::class.java)

        enableEdgeToEdge()

        // PROVERA DEEP LINKA PRI POKRETANJU
        handleDeepLink(intent)

        setContent {
            val navController = rememberNavController()

            var startDestination by remember { mutableStateOf<String?>(null) }
            var isCheckingAuth by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                startDestination = determineStartDestination(
                    tokenToExchange = tokenToExchangeState.value,
                    resetToken = resetTokenState.value,
                    prefsManager = prefsManager
                )
                isCheckingAuth = false
            }

            if (isCheckingAuth || startDestination == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Učitavanje...")
                    }
                }
            } else {
                NavHost(navController = navController, startDestination = startDestination!!) {
                    composable(Routes.Home) {
                        MainScreen(searchViewModelFactory = searchViewModelFactory,meetingsViewModelFactory = meetingsViewModelFactory)
                    }

                    composable(Routes.Registration) {
                        RegistrationScreen(navController, registrationViewModel)
                    }

                    composable(Routes.Login) {
                        val loginFactory = LoginViewModelFactory(prefsManager)
                        val loginViewModel: LoginViewModel = viewModel(factory = loginFactory)
                        Login(navController = navController, viewModel = loginViewModel)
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

//                    composable(Routes.AcademicDetails) {
//                        AcademicDetailsScreen(navController, academicViewModel)
//                    }

                    composable(Routes.Map) {
                        MapScreen(navController)
                    }

//                    composable(Routes.Profil) {
//                        ProfileScreen(navController, onInterestsClick = {
//                            navController.navigate(Routes.Interests)
//                        })
//                    }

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

                    composable(Routes.ForgotPassword) {
                        ForgotPassword(navController)
                    }
                }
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

    private suspend fun determineStartDestination(
        tokenToExchange: String?,
        resetToken: String?,
        prefsManager: SharedPreferencesManager
    ): String {
        if (tokenToExchange != null) {
            Log.d(TAG, "📧 Deeplink token detektovan, idi na Verification")
            return Routes.Verification
        }

        if (resetToken != null) {
            Log.d(TAG, "🔑 Reset password token detektovan, idi na ResetPassword")
            return Routes.ResetPassword
        }

        val jwtToken = prefsManager.getJwtToken()
        if (jwtToken == null) {
            Log.d(TAG, "❌ Nema JWT tokena, idi na Login")
            return Routes.Login
        }

        val isValid = validateJwtToken()
        if (!isValid) {
            Log.d(TAG, "⚠️ JWT token nije validan, pokušaj refresh")
            val refreshToken = prefsManager.getRefreshToken()
            if (refreshToken.isNullOrEmpty()) {
                Log.d(TAG, "❌ Nema refresh tokena, izloguj korisnika")
                prefsManager.clearAll()
                return Routes.Login
            }

            val refreshSuccess = attemptTokenRefresh(refreshToken, prefsManager)
            if (!refreshSuccess) {
                Log.d(TAG, "❌ Refresh nije uspeo, izloguj korisnika")
                prefsManager.clearAll()
                return Routes.Login
            }
            Log.d(TAG, "✅ Token uspešno refresh-ovan")
        }

        val jwtPayload = parseJwtPayload(prefsManager.getJwtToken())
        val profileCompleted = jwtPayload?.optBoolean("profileCompleted", false) ?: false

        return if (profileCompleted) {
            Log.d(TAG, "✅ Profil popunjen, idi na Home")
            Routes.Home
        } else {
            Log.d(TAG, "⚠️ Profil nije popunjen, idi na AcademicDetails")
            Routes.AcademicDetails
        }
    }

    private suspend fun validateJwtToken(): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                val response = RetrofitClient.service.testJwt()
                response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Greška pri validaciji JWT tokena", e)
            false
        }
    }

    private fun parseJwtPayload(jwtToken: String?): JSONObject? {
        if (jwtToken == null) return null

        return try {
            val parts = jwtToken.split(".")
            if (parts.size != 3) {
                Log.e(TAG, "❌ JWT token nema 3 dela")
                return null
            }

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP)
            val decodedString = String(decodedBytes, Charsets.UTF_8)

            val jsonObject = JSONObject(decodedString)
            Log.d(TAG, "📄 JWT Payload: $decodedString")

            jsonObject
        } catch (e: Exception) {
            Log.e(TAG, "❌ Greška pri dekodiranju JWT tokena", e)
            null
        }
    }

    private suspend fun attemptTokenRefresh(
        refreshToken: String,
        prefsManager: SharedPreferencesManager
    ): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                val request = RefreshJwtRequestDto(refreshToken)
                val response = RetrofitClient.serviceWithoutAuth.refreshJwtToken(request)

                if (response.isSuccessful && response.body() != null) {
                    val newJwt = response.body()!!.jwtToken
                    val newRefresh = response.body()!!.refreshToken

                    prefsManager.saveJwtToken(newJwt)
                    prefsManager.saveRefreshToken(newRefresh)
                    Log.d(TAG, "✅ Tokeni uspešno refresh-ovani")
                    true
                } else {
                    Log.e(TAG, "❌ Refresh API poziv nije uspeo: ${response.code()}")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Greška pri refresh-ovanju tokena", e)
            false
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text("Verifikacija u toku...")
            }
        }

        LaunchedEffect(token) {
            try {
                Log.d(TAG, "➡️ Exchange započet")
                Log.d(TAG, "📨 Verification token: $token")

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