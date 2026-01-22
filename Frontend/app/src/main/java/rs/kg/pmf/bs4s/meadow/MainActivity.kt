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
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory
import rs.kg.pmf.bs4s.meadow.Services.RecommendationApi
import rs.kg.pmf.bs4s.meadow.Services.RecommendationService
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.pages.*
import rs.kg.pmf.bs4s.meadow.managers.LocationManager // ✅ DODATO
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

//const val BASE_URL = "http://softeng.pmf.kg.ac.rs:10026/" //Deploy
//const val BASE_IMAGE_URL = "http://softeng.pmf.kg.ac.rs:10026" //Deploy
const val BASE_URL = "http://10.0.2.2:5051/" //Base
//const val BASE_URL = "http://10.0.2.2:5000/" // Za docker

const val BASE_IMAGE_URL = "http://192.168.0.26:5000"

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
        initializeFCM()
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

        val initialToken = extractTokenFromIntent(intent)
        tokenToExchangeState.value = initialToken

        setContent {
            val navController = rememberNavController()
            val tokenToExchange by tokenToExchangeState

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
                startDestination = determineStartDestination(
                    tokenToExchange = tokenToExchange,
                    prefsManager = prefsManager
                )
                isCheckingAuth = false

                if (startDestination == Routes.Home || startDestination == Routes.AcademicDetails) {
                    handleLocationPermissionsAndTracking()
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
                        MainScreen(
                            searchViewModelFactory = searchViewModelFactory,
                            homeViewModelFactory = homeViewModelFactory,
                            navController
                        )
                    }
//                    composable(Routes.Home) {
//                        MainScreen(searchViewModelFactory = searchViewModelFactory, navController)
//                    }

                    composable(Routes.Registration) {
                        RegistrationScreen(navController, registrationViewModel)
                    }
                    composable(Routes.Map) {
                        MapScreen(navController)
                    }
                    composable(Routes.Login) {
                        val loginFactory =
                            LoginViewModelFactory(prefsManager, context = this@MainActivity)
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
                    composable(Routes.AcademicDetails) {
                        AcademicDetailsScreen(navController, academicViewModel)
                    }
                    composable(Routes.Map) {
                        MapScreen(navController)
                    }

                    composable(Routes.BannedScreen){
                        BannedAccountScreen({
                            prefsManager.clearAll();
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

        // Prosleđujemo LocationManager-u da handluje rezultat
        LocationManager.handlePermissionResult(requestCode, grantResults, this)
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
            val fragToken =
                fragParams["token"] ?: fragParams["jwt"] ?: fragParams["access_token"]
            if (!fragToken.isNullOrEmpty()) return fragToken
        }

        return null
    }

    private suspend fun determineStartDestination( tokenToExchange: String?, prefsManager: SharedPreferencesManager): String {

        if (tokenToExchange != null) {
            Log.d(TAG, "📧 Deeplink token detektovan, idi na Verification")
            return Routes.Verification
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
            Log.d(TAG, "🔍 JWT Payload: $decodedString")

            jsonObject
        } catch (e: Exception) {
            Log.e(TAG, "❌ Greška pri dekodiranju JWT tokena", e)
            null
        }
    }

    private suspend fun attemptTokenRefresh( refreshToken: String, prefsManager: SharedPreferencesManager): Boolean {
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
                Log.d(TAG, "🔨 Verification token: $token")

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

    // Nova funkcija za upravljanje dozvolama i tracking-om
    private fun handleLocationPermissionsAndTracking() {
        if (LocationManager.hasLocationPermissions(this)) {
            Log.d("MainActivity", "✅ Dozvole za lokaciju već postoje - pokrećem tracking")
            LocationManager.startLocationTracking(this)
        } else {
            Log.d("MainActivity", "📋 Tražim dozvole za lokaciju")
            LocationManager.requestLocationPermissions(this)
        }
    }

//    override fun onNewIntent(intent: Intent?) {
//        super.onNewIntent(intent)
//        setIntent(intent)
//        val token = extractTokenFromIntent(intent)
//        tokenToExchangeState.value = token
//    }
//
//    private fun extractTokenFromIntent(intent: Intent?): String? {
//        val data: Uri? = intent?.data
//        if (data == null) {
//            return intent?.getStringExtra("token")
//        }
//
//        val queryToken = data.getQueryParameter("token")
//        if (!queryToken.isNullOrEmpty()) return queryToken
//
//        val fragment = data.fragment
//        if (!fragment.isNullOrEmpty()) {
//            val fragParams = fragment.split("&").mapNotNull {
//                val parts = it.split("=")
//                if (parts.size == 2) parts[0] to parts[1] else null
//            }.toMap()
//            val fragToken =
//                fragParams["token"] ?: fragParams["jwt"] ?: fragParams["access_token"]
//            if (!fragToken.isNullOrEmpty()) return fragToken
//        }
//
//        return null
//    }
//
//    private suspend fun determineStartDestination(
//        tokenToExchange: String?,
//        prefsManager: SharedPreferencesManager
//    ): String {
//        if (tokenToExchange != null) {
//            Log.d(TAG, "📧 Deeplink token detektovan, idi na Verification")
//            return Routes.Verification
//        }
//
//        val jwtToken = prefsManager.getJwtToken()
//        if (jwtToken == null) {
//            Log.d(TAG, "❌ Nema JWT tokena, idi na Login")
//            LocationManager.stopLocationTracking(this)
//            return Routes.Login
//        }
//
//        val isValid = validateJwtToken()
//        if (!isValid) {
//            Log.d(TAG, "⚠️ JWT token nije validan, pokušaj refresh")
//            val refreshToken = prefsManager.getRefreshToken()
//            if (refreshToken.isNullOrEmpty()) {
//                Log.d(TAG, "❌ Nema refresh tokena, izloguj korisnika")
//                prefsManager.clearAll()
//                LocationManager.stopLocationTracking(this)
//                return Routes.Login
//            }
//
//            val refreshSuccess = attemptTokenRefresh(refreshToken, prefsManager)
//            if (!refreshSuccess) {
//                Log.d(TAG, "❌ Refresh nije uspeo, izloguj korisnika")
//                prefsManager.clearAll()
//                LocationManager.stopLocationTracking(this)
//                return Routes.Login
//            }
//            Log.d(TAG, "✅ Token uspešno refresh-ovan")
//        }
//
//        val jwtPayload = parseJwtPayload(prefsManager.getJwtToken())
//        val profileCompleted = jwtPayload?.optBoolean("profileCompleted", false) ?: false
//
//        return if (profileCompleted) {
//            Log.d(TAG, "✅ Profil popunjen, idi na Home")
//            Routes.Home
//        } else {
//            Log.d(TAG, "⚠️ Profil nije popunjen, idi na AcademicDetails")
//            Routes.AcademicDetails
//        }
//    }
//
//    private suspend fun validateJwtToken(): Boolean {
//        return try {
//            withContext(Dispatchers.IO) {
//                val response = RetrofitClient.service.testJwt()
//                response.isSuccessful
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "❌ Greška pri validaciji JWT tokena", e)
//            false
//        }
//    }
//
//    private fun parseJwtPayload(jwtToken: String?): JSONObject? {
//        if (jwtToken == null) return null
//
//        return try {
//            val parts = jwtToken.split(".")
//            if (parts.size != 3) {
//                Log.e(TAG, "❌ JWT token nema 3 dela")
//                return null
//            }
//
//            val payload = parts[1]
//            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP)
//            val decodedString = String(decodedBytes, Charsets.UTF_8)
//
//            val jsonObject = JSONObject(decodedString)
//            Log.d(TAG, "🔍 JWT Payload: $decodedString")
//
//            jsonObject
//        } catch (e: Exception) {
//            Log.e(TAG, "❌ Greška pri dekodiranju JWT tokena", e)
//            null
//        }
//    }
//
//    private suspend fun attemptTokenRefresh(
//        refreshToken: String,
//        prefsManager: SharedPreferencesManager
//    ): Boolean {
//        return try {
//            withContext(Dispatchers.IO) {
//                val request = RefreshJwtRequestDto(refreshToken)
//                val response = RetrofitClient.serviceWithoutAuth.refreshJwtToken(request)
//
//                if (response.isSuccessful && response.body() != null) {
//                    val newJwt = response.body()!!.jwtToken
//                    val newRefresh = response.body()!!.refreshToken
//
//                    prefsManager.saveJwtToken(newJwt)
//                    prefsManager.saveRefreshToken(newRefresh)
//                    Log.d(TAG, "✅ Tokeni uspešno refresh-ovani")
//                    true
//                } else {
//                    Log.e(TAG, "❌ Refresh API poziv nije uspeo: ${response.code()}")
//                    false
//                }
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "❌ Greška pri refresh-ovanju tokena", e)
//            false
//        }
//    }
//
//    @Composable
//    private fun VerificationExchangeScreen(
//        token: String,
//        onExchangeSuccess: () -> Unit,
//        onExchangeFailed: () -> Unit,
//        prefsManager: SharedPreferencesManager
//    ) {
//        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
//            Column(horizontalAlignment = Alignment.CenterHorizontally) {
//                CircularProgressIndicator()
//                Spacer(modifier = Modifier.height(16.dp))
//                Text("Verifikacija u toku...")
//            }
//        }
//
//        LaunchedEffect(token) {
//            try {
//                Log.d(TAG, "➡️ Exchange započet")
//                Log.d(TAG, "🔨 Verification token: $token")
//
//                val body = VerifyRequestDto(token)
//
//                val result: TokenResponseDto = withContext(Dispatchers.IO) {
//                    userService.exchangeVerificationToken(body)
//                }
//
//                Log.d(TAG, "✅ Exchange response primljen")
//                Log.d(TAG, "🔐 JWT token: ${result.jwtToken}")
//                Log.d(TAG, "♻️ Refresh token: ${result.refreshToken}")
//
//                if (!result.jwtToken.isNullOrEmpty() && !result.refreshToken.isNullOrEmpty()) {
//                    prefsManager.saveJwtToken(result.jwtToken)
//                    prefsManager.saveRefreshToken(result.refreshToken)
//
//                    Log.d(TAG, "💾 Tokeni sačuvani u SharedPreferences")
//                } else {
//                    Log.e(TAG, "❌ Tokeni su NULL ili prazni")
//                    onExchangeFailed()
//                    return@LaunchedEffect
//                }
//
//                onExchangeSuccess()
//
//            } catch (e: Exception) {
//                Log.e(TAG, "🔥 Greška tokom exchange-a", e)
//                onExchangeFailed()
//            }
//        }
//    }
}