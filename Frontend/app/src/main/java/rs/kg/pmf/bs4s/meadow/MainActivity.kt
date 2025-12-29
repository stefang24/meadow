jiki
jiki27
Sharing their screen

⇂00qnloɓ

 — Yesterday at 10:31 AM
cekaj smaraju me jos
jiki — Yesterday at 1:23 PM
Znaci napravim ove promen koje cu da korstim i to su fazon iz klase vidim sta mi sve treba sta se salje itd, onda krecem ovo given mi bukv samo da napravim rezervaciju 
I onda when and saljem stvari kao string osim ako je broj onda je broj i pisrm na kraju {string} 
I ispod ide fja I u njoj cuvam ova sranja sto saljem tj cuvam ih u one gore sto sam pravila i sve tako do kraja i na kraju kazem potvrdi jer imam u rezervaciji potvrdi a  u potvrdi zapravo setujem sve ove vrednosti u moju rezervaciju I stampam poruku tj proveravam da li je dobra pptuka stigla 
I u then stampam tu poruku
⇂00qnloɓ

 — Yesterday at 1:27 PM
da
jiki — Yesterday at 1:27 PM
Top
Nisam upalila intelij
Tkd
Idemo bas na mds
Mdq
⇂00qnloɓ

 — Yesterday at 1:28 PM
jao kulturna
xD
jiki — Yesterday at 1:29 PM
Jesam
Ovo je proradio uticaj
Ovih iz ts
Jer sam usla na insta
I videla nesto sto izbacili
I setila se da oni to stalno pricali
Pred svaki klk
⇂00qnloɓ

 — Yesterday at 1:32 PM
sta nre
bre
nisam te bas najboilje razumeo
jiki — Yesterday at 1:32 PM
Ma nbt
⇂00qnloɓ

 — Yesterday at 1:32 PM
.
jiki — Yesterday at 1:32 PM
Ovih iz trstenika
⇂00qnloɓ

 — Yesterday at 1:32 PM
aaaaaaaaaaa
jiki — Yesterday at 1:32 PM
Jebalo te ne znas skracenice gradova
Ja nmg
⇂00qnloɓ

 — Yesterday at 1:32 PM
dbr bas sada mng trazis od mene da ts asocira na trstenik
jiki — Yesterday at 1:32 PM
????
⇂00qnloɓ

 — Yesterday at 1:32 PM
znam ali nikada mi to ne padne na pamet
isk
jiki — Yesterday at 1:33 PM
Zar se nisi kao mali igrao da pogadjas tablice
Msmm ja to stalno
I sad
Kad idemo na more isto
⇂00qnloɓ

 — Yesterday at 1:37 PM
jesam
ali ja rec kao trstenik samo  mozda 20 puta u zivotu pomenuo
ne pada mi otmah na pamet ona
moras i feature da naucis
kako se pisu nemoj to  da zaboravis
jiki — Yesterday at 1:48 PM
O jebem mu
Super
jiki
 started a call that lasted 14 minutes. — Yesterday at 2:41 PM
jiki — Yesterday at 9:02 PM
Pali se
⇂00qnloɓ

 — Yesterday at 9:02 PM
vazi
jiki
 started a call that lasted 23 minutes. — Yesterday at 9:09 PM
You missed a call from 
⇂00qnloɓ
 that lasted 3 minutes. — Yesterday at 9:51 PM
⇂00qnloɓ

 — Yesterday at 9:57 PM
cek]
jiki
 started a call that lasted 4 hours. — Yesterday at 9:58 PM
⇂00qnloɓ

 — 12:03 AM
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET"/>
    <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
Expand
message.txt
5 KB
package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen
import android.content.Intent
import android.net.Uri
Expand
message.txt
13 KB
jiki
 started a call. — 2:08 PM
⇂00qnloɓ

 — 2:55 PM
# 1. Pređi na dev i povuci najnovije izmene
git checkout dev
git pull origin dev

# 2. Pređi na meeting granu
git checkout meeting

# 3. Rebase meeting na dev
git rebase dev
jiki — 3:00 PM
using MapsterMapper;
using Meadow.Models.Configuration;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
using Microsoft.Extensions.Options;
Expand
message.txt
19 KB
⇂00qnloɓ

 — 3:07 PM
using MapsterMapper;
using Meadow.Models.Configuration;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;
using Microsoft.Extensions.Options;
Expand
message.txt
18 KB
jiki — 3:13 PM
package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen
import android.content.Intent
import android.net.Uri
Expand
message.txt
19 KB
jiki — 3:21 PM
package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen

import android.content.Intent
Expand
message.txt
21 KB
⇂00qnloɓ

 — 3:23 PM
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
⇂00qnloɓ

 — 3:38 PM
package rs.kg.pmf.bs4s.meadow

import ApiService
import MainScreen

import android.content.Intent
Expand
message.txt
16 KB
﻿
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
import rs.kg.pmf.bs4s.meadow.pages.*
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtRequestDto
import android.util.Base64
import org.json.JSONObject
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory

//const val BASE_URL = "http://10.0.2.2:5000/" Za Docker kada se koristi Emulator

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

private const val TAG = "MEADOW_LOG"
val ApiViewModelFactory = ApiViewModelFactory(apiService)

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

            var startDestination by remember { mutableStateOf<String?>(null) }
            var isCheckingAuth by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                startDestination = determineStartDestination(
                    tokenToExchange = tokenToExchangeState.value,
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
            }
            else {
                NavHost(navController = navController, startDestination = startDestination!!) {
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
                    composable(Routes.Map){
                        MapScreen(navController)
                    }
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
        prefsManager: SharedPreferencesManager
    ): String {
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
}