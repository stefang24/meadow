package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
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
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.Services.SearchService
import rs.kg.pmf.bs4s.meadow.Services.UserSearchApi
import rs.kg.pmf.bs4s.meadow.Services.UserService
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
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtRequestDto
//import rs.kg.pmf.bs4s.meadow.repository.MeetingsRepository
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory
import rs.kg.pmf.bs4s.meadow.Services.RecommendationApi
import rs.kg.pmf.bs4s.meadow.Services.RecommendationService
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.pages.*
import rs.kg.pmf.bs4s.meadow.manager.LocationManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModelFactory

//const val BASE_URL = "http://softeng.pmf.kg.ac.rs:10036/" //Deploy
//const val BASE_IMAGE_URL = "http://softeng.pmf.kg.ac.rs:10036" //Deploy
const val BASE_URL = "http://192.168.0.26:5000/" //Base
//const val BASE_URL = "http://10.0.2.2:5000/" // Za docker

const val BASE_IMAGE_URL = "http://192.168.0.26:5000"

val retrofit: Retrofit = Retrofit.Builder()
    .baseUrl(BASE_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

val userService: UserService = retrofit.create(UserService::class.java)

val searchService: SearchService = SearchService()

val searchViewModelFactory = SearchViewModelFactory(searchService)
val academicService: AcademicService = retrofit.create(AcademicService::class.java)

val apiService: ApiService = retrofit.create(ApiService::class.java)
private const val TAG = "MAIN_ACTIVITY"
val ApiViewModelFactory = ApiViewModelFactory(apiService)

class MainActivity : ComponentActivity() {

    // Odvojeni state-ovi za verification i reset password
    private var verificationTokenState = mutableStateOf<String?>(null)
    private var resetPasswordTokenState = mutableStateOf<String?>(null)

    private var isUserBannedState = mutableStateOf(false)



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this) {
            runOnUiThread {
                isUserBannedState.value = true
            }
        }
        val prefsManager = SharedPreferencesManager(this)
        initializeFCM()
        //val meetingsApi: MeetingsApi = RetrofitClient.meetingsApi
        val meetingsApi: MeetingsApi = RetrofitClient.meetingsApi
        val meetingsViewModelFactory = MeetingsListViewModelFactory(meetingsApi)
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
                    return AcademicDetailsViewModel(prefsManager, this@MainActivity) as T
                }
                throw IllegalArgumentException()
            }
        }

        val registrationViewModel =
            ViewModelProvider(this, registrationFactory).get(RegistrationViewModel::class.java)

        val academicViewModel =
            ViewModelProvider(this, academicFactory).get(AcademicDetailsViewModel::class.java)

        enableEdgeToEdge()

        // Izvlačenje tokena iz initijalnog intenta
        val intentData = extractDataFromIntent(intent)
        verificationTokenState.value = intentData.verificationToken
        resetPasswordTokenState.value = intentData.resetPasswordToken

        Log.d(TAG, "📦 Initial state - verificationToken: ${intentData.verificationToken}")
        Log.d(TAG, "📦 Initial state - resetPasswordToken: ${intentData.resetPasswordToken}")

        setContent {
            val navController = rememberNavController()

            val isBanned by isUserBannedState // "Slušamo" promenu

            // ✅ Ovaj blok će se pokrenuti čim isBanned postane true
            LaunchedEffect(isBanned) {
                if (isBanned) {
                    navController.navigate(Routes.BannedScreen) {
                        popUpTo(0) { inclusive = true } // Briše istoriju
                    }
                }
            }

            val verificationToken by verificationTokenState
            val resetPasswordToken by resetPasswordTokenState

            var startDestination by remember { mutableStateOf<String?>(null) }
            var isCheckingAuth by remember { mutableStateOf(true) }

            // Create authenticated recommendation service
            val recommendationApi = remember {
                RetrofitClient.recommendationService
            }
            val recommendationService = remember {
                RecommendationService(recommendationApi)
            }
            val homeViewModelFactory = remember {
                HomeViewModelFactory(recommendationService)
            }

            LaunchedEffect(Unit) {
                Log.d(TAG, "🔄 LaunchedEffect - Determining start destination")
                Log.d(TAG, "  verificationToken: $verificationToken")
                Log.d(TAG, "  resetPasswordToken: $resetPasswordToken")

                startDestination = determineStartDestination(
                    verificationToken = verificationToken,
                    resetPasswordToken = resetPasswordToken,
                    prefsManager = prefsManager
                )

                Log.d(TAG, "🎯 Start destination determined: $startDestination")
                isCheckingAuth = false

                if (startDestination == Routes.Home || startDestination == Routes.AcademicDetails) {
                    handleLocationPermissionsAndTracking()
                }
            }

            // Praćenje promena resetPasswordToken-a
            LaunchedEffect(resetPasswordToken) {
                if (resetPasswordToken != null && !isCheckingAuth && startDestination != null) {
                    Log.d(TAG, "🔄 Reset password token changed, navigating to ResetPassword")
                    navController.navigate(Routes.ResetPassword) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            // Praćenje promena verificationToken-a
            LaunchedEffect(verificationToken) {
                if (verificationToken != null && !isCheckingAuth && startDestination != null) {
                    // ✅ Navigiraj samo ako NISMO već na Verification screenu
                    if (navController.currentDestination?.route != Routes.Verification) {
                        Log.d(TAG, "🔄 Verification token changed, navigating to Verification")
                        navController.navigate(Routes.Verification) {
                            popUpTo(0) { inclusive = true }
                        }
                    } else {
                        Log.d(TAG, "ℹ️ Already on Verification screen, skipping navigation")
                    }
                }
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
                        // ⭐ This goes to MainScreen, which has the bottom nav
                        MainScreen(
                            searchViewModelFactory = searchViewModelFactory,
                            meetingsViewModelFactory = meetingsViewModelFactory as MeetingsListViewModelFactory,
                            homeViewModelFactory = homeViewModelFactory,
                            navController  // ⭐ Pass the outer navController for logout
                        )
                    }

                    composable(Routes.Registration) {
                        RegistrationScreen(navController, registrationViewModel)
                    }

                    composable(Routes.Map) {
                        MapScreen(navController)
                    }

                    composable(Routes.Login) {
                        val loginFactory = LoginViewModelFactory(prefsManager, context = this@MainActivity)
                        val loginViewModel: LoginViewModel = viewModel(factory = loginFactory)
                        Login(navController = navController, viewModel = loginViewModel)
                    }

                    composable(Routes.Verification) {
                        val token = verificationTokenState.value

                        // ✅ Automatski resetuj token kada napustiš ovaj screen
                        DisposableEffect(Unit) {
                            onDispose {
                                Log.d(TAG, "🧹 Verification screen disposed, clearing token")
                                verificationTokenState.value = null
                            }
                        }

                        if (!token.isNullOrEmpty()) {
                            var exchangeResult by remember { mutableStateOf<Boolean?>(null) }

                            VerificationExchangeScreen(
                                token = token,
                                onExchangeComplete = { success ->
                                    exchangeResult = success
                                },
                                prefsManager = prefsManager
                            )

                            // ✅ Samo navigiraj - token će se automatski resetovati u onDispose
                            LaunchedEffect(exchangeResult) {
                                when (exchangeResult) {
                                    true -> {
                                        Log.d(TAG, "✅ Verification successful, navigating to AcademicDetails")
                                        navController.navigate(Routes.AcademicDetails) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                    false -> {
                                        Log.e(TAG, "❌ Verification failed, navigating to Login")
                                        navController.navigate(Routes.Login) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                    null -> { /* još uvek čeka */ }
                                }
                            }
                        } else {
                            Verification(navController)
                        }
                    }

                    composable(Routes.AcademicDetails) {
                        AcademicDetailsScreen(navController, academicViewModel)
                    }

                    composable(Routes.ForgotPassword) {
                        ForgotPassword(navController = navController)
                    }

                    composable(Routes.ResetPassword) {
                        val token = resetPasswordTokenState.value

                        Log.d(TAG, "🔐 ResetPassword composable - token: $token")

                        if (!token.isNullOrEmpty()) {
                            ResetPasswordScreen(
                                token = token,
                                navController = navController,
                                onSuccess = {
                                    Log.d(TAG, "✅ Password reset successful")
                                    resetPasswordTokenState.value = null
                                    navController.navigate(Routes.Login) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        } else {
                            Log.e(TAG, "❌ No reset token available, redirecting to Login")
                            LaunchedEffect(Unit) {
                                navController.navigate(Routes.Login) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    }

                    composable(Routes.BannedScreen) {
                        BannedAccountScreen({
                            prefsManager.clearAll()
                            navController.navigate(Routes.Login)
                        })
                    }
                }
            }
        }
    }

    // Override za handling permission rezultata
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        LocationManager.handlePermissionResult(requestCode, grantResults, this)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)

        Log.d(TAG, "🔄 onNewIntent called")

        val intentData = extractDataFromIntent(intent)

        if (intentData.resetPasswordToken != null) {
            Log.d(TAG, "🔑 Reset password token detected: ${intentData.resetPasswordToken}")
            resetPasswordTokenState.value = intentData.resetPasswordToken
            verificationTokenState.value = null
        } else if (intentData.verificationToken != null) {
            Log.d(TAG, "📧 Verification token detected: ${intentData.verificationToken}")
            verificationTokenState.value = intentData.verificationToken
            resetPasswordTokenState.value = null
        }
    }

    data class IntentData(
        val verificationToken: String? = null,
        val resetPasswordToken: String? = null
    )

    private fun extractDataFromIntent(intent: Intent?): IntentData {
        if (intent == null) {
            Log.d(TAG, "⚠️ Intent is null")
            return IntentData()
        }

        val data: Uri? = intent.data

        Log.d(TAG, "📱 Extracting data from intent")
        Log.d(TAG, "  Intent action: ${intent.action}")
        Log.d(TAG, "  Intent data URI: $data")

        if (data == null) {
            Log.d(TAG, "  No URI data in intent")
            return IntentData()
        }

        val scheme = data.scheme
        val host = data.host
        val path = data.path
        val fullUri = data.toString()

        Log.d(TAG, "  📱 Deep link details:")
        Log.d(TAG, "    Full URI: $fullUri")
        Log.d(TAG, "    Scheme: $scheme")
        Log.d(TAG, "    Host: $host")
        Log.d(TAG, "    Path: $path")

        // Parsiranje meadowapp:// scheme-a
        if (scheme == "meadowapp") {
            when (host) {
                "reset-password" -> {
                    Log.d(TAG, "  🔑 RESET PASSWORD deep link detected")

                    when (path) {
                        "/confirm" -> {
                            val token = data.getQueryParameter("token")
                            Log.d(TAG, "    Confirm path - token: $token")
                            if (!token.isNullOrEmpty()) {
                                return IntentData(resetPasswordToken = token)
                            }
                        }
                        "/failed" -> {
                            val message = data.getQueryParameter("message")
                            Log.e(TAG, "    Failed path - message: $message")
                            return IntentData()
                        }
                        else -> {
                            val token = data.getQueryParameter("token")
                            Log.d(TAG, "    No specific path, checking token: $token")
                            if (!token.isNullOrEmpty()) {
                                return IntentData(resetPasswordToken = token)
                            }
                        }
                    }
                }

                "verify" -> {
                    Log.d(TAG, "  📧 VERIFICATION deep link detected")

                    when (path) {
                        "/success" -> {
                            val token = data.getQueryParameter("token")
                            Log.d(TAG, "    Success path - token: $token")
                            if (!token.isNullOrEmpty()) {
                                return IntentData(verificationToken = token)
                            }
                        }
                        "/failed" -> {
                            val message = data.getQueryParameter("message")
                            Log.e(TAG, "    Failed path - message: $message")
                            return IntentData()
                        }
                        else -> {
                            val token = data.getQueryParameter("token")
                            Log.d(TAG, "    No specific path, checking token: $token")
                            if (!token.isNullOrEmpty()) {
                                return IntentData(verificationToken = token)
                            }
                        }
                    }
                }

                else -> {
                    Log.w(TAG, "  ⚠️ Unknown host: $host")
                }
            }
        }

        // Fallback na staru logiku (za kompatibilnost)
        val queryToken = data.getQueryParameter("token")
        if (!queryToken.isNullOrEmpty()) {
            Log.d(TAG, "  📧 Found token in query parameter (fallback)")
            return IntentData(verificationToken = queryToken)
        }

        val fragment = data.fragment
        if (!fragment.isNullOrEmpty()) {
            val fragParams = fragment.split("&").mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val fragToken = fragParams["token"] ?: fragParams["jwt"] ?: fragParams["access_token"]
            if (!fragToken.isNullOrEmpty()) {
                Log.d(TAG, "  📧 Found token in fragment (fallback)")
                return IntentData(verificationToken = fragToken)
            }
        }

        Log.d(TAG, "  ❌ No valid deep link found")
        return IntentData()
    }

    private suspend fun determineStartDestination(
        verificationToken: String?,
        resetPasswordToken: String?,
        prefsManager: SharedPreferencesManager
    ): String {
        Log.d(TAG, "🎯 Determining start destination...")
        Log.d(TAG, "  resetPasswordToken: $resetPasswordToken")
        Log.d(TAG, "  verificationToken: $verificationToken")

        // Reset password ima prioritet
        if (resetPasswordToken != null) {
            Log.d(TAG, "  🔑 Reset password token detected → ResetPassword")
            return Routes.ResetPassword
        }

        // Zatim verification
        if (verificationToken != null) {
            Log.d(TAG, "  📧 Verification token detected → Verification")
            return Routes.Verification
        }

        // Provera JWT tokena
        val jwtToken = prefsManager.getJwtToken()
        if (jwtToken == null) {
            Log.d(TAG, "  ❌ No JWT token → Login")
            return Routes.Login
        }

        val isValid = validateJwtToken()
        if (!isValid) {
            Log.d(TAG, "  ⚠️ JWT invalid, attempting refresh...")
            val refreshToken = prefsManager.getRefreshToken()
            if (refreshToken.isNullOrEmpty()) {
                Log.d(TAG, "  ❌ No refresh token → Login")
                prefsManager.clearAll()
                return Routes.Login
            }

            val refreshSuccess = attemptTokenRefresh(refreshToken, prefsManager)
            if (!refreshSuccess) {
                Log.d(TAG, "  ❌ Refresh failed → Login")
                prefsManager.clearAll()
                return Routes.Login
            }
            Log.d(TAG, "  ✅ Token refreshed successfully")
        }

        val jwtPayload = parseJwtPayload(prefsManager.getJwtToken())
        val profileCompleted = jwtPayload?.optBoolean("profileCompleted", false) ?: false

        return if (profileCompleted) {
            Log.d(TAG, "  ✅ Profile completed → Home")
            Routes.Home
        } else {
            Log.d(TAG, "  ⚠️ Profile not completed → AcademicDetails")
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
            Log.e(TAG, "❌ JWT validation error", e)
            false
        }
    }

    private fun parseJwtPayload(jwtToken: String?): JSONObject? {
        if (jwtToken == null) return null

        return try {
            val parts = jwtToken.split(".")
            if (parts.size != 3) {
                Log.e(TAG, "❌ JWT token doesn't have 3 parts")
                return null
            }

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP)
            val decodedString = String(decodedBytes, Charsets.UTF_8)

            val jsonObject = JSONObject(decodedString)
            Log.d(TAG, "📄 JWT Payload: $decodedString")

            jsonObject
        } catch (e: Exception) {
            Log.e(TAG, "❌ JWT decode error", e)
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
                    Log.d(TAG, "✅ Tokens refreshed successfully")
                    true
                } else {
                    Log.e(TAG, "❌ Refresh failed: ${response.code()}")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Token refresh error", e)
            false
        }
    }

    private fun initializeFCM() {
        val prefsManager = SharedPreferencesManager(this)

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w("FCM", "Fetching FCM token failed", task.exception)
                return@addOnCompleteListener
            }

            val token = task.result
            Log.d("FCM", "FCM Token: $token")

            prefsManager.saveFcmToken(token)

            val userId = prefsManager.getUserId()
            val jwtToken = prefsManager.getJwtToken()

            if (userId != 0L && jwtToken != null) {
                sendTokenToServer(token)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission()
        }
    }

    public fun sendTokenToServer(fcmToken: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.notificationService.registerFcmToken(
                    mapOf("fcmToken" to fcmToken)
                )
                if (response.isSuccessful) {
                    Log.d("FCM", "Token sent to server successfully")
                } else {
                    Log.e("FCM", "Failed to send token: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e("FCM", "Error sending token: ${e.message}")
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun requestNotificationPermission() {
        val permissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                Log.d("FCM", "Notification permission granted")
            } else {
                Log.d("FCM", "Notification permission denied")
            }
        }

        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    // ✅ NOVA FUNKCIJA: Jednostavniji callback bez navigacije
    @Composable
    private fun VerificationExchangeScreen(
        token: String,
        onExchangeComplete: (Boolean) -> Unit, // ✅ Samo vraća success/failure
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
                Log.d(TAG, "📧 Starting verification exchange")
                Log.d(TAG, "  Verification token: $token")

                val body = VerifyRequestDto(token)

                val result: TokenResponseDto = withContext(Dispatchers.IO) {
                    userService.exchangeVerificationToken(body)
                }

                Log.d(TAG, "✅ Exchange response received")
                Log.d(TAG, "  JWT token: ${result.jwtToken}")
                Log.d(TAG, "  Refresh token: ${result.refreshToken}")

                if (!result.jwtToken.isNullOrEmpty() && !result.refreshToken.isNullOrEmpty()) {
                    prefsManager.saveJwtToken(result.jwtToken)
                    prefsManager.saveRefreshToken(result.refreshToken)
                    Log.d(TAG, "💾 Tokens saved to SharedPreferences")

                    onExchangeComplete(true) // ✅ Uspeh
                } else {
                    Log.e(TAG, "❌ Tokens are NULL or empty")
                    onExchangeComplete(false) // ✅ Neuspeh
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ Exchange error", e)
                onExchangeComplete(false) // ✅ Neuspeh
            }
        }
    }

    private fun handleLocationPermissionsAndTracking() {
        if (LocationManager.hasLocationPermissions(this)) {
            Log.d("MainActivity", "✅ Dozvole za lokaciju već postoje - pokrećem tracking")
            LocationManager.startLocationTracking(this)
        } else {
            Log.d("MainActivity", "📋 Tražim dozvole za lokaciju")
            LocationManager.requestLocationPermissions(this)
        }
    }
}