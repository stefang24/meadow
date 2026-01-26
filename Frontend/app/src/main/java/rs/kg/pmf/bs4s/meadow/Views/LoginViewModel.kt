package rs.kg.pmf.bs4s.meadow.Views

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.LoginRequestDto
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.manager.LocationManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedIn: Boolean = false,
    val isBanned: Boolean = false,
    val profileCompleted: Boolean = false
)
class LoginViewModel(
    private val prefsManager: SharedPreferencesManager,
    private val context: Context
) : ViewModel() {

    private val userService = RetrofitClient.serviceWithoutAuth

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun onEmailChange(newEmail: String) {
        _uiState.value = _uiState.value.copy(email = newEmail)
    }

    fun onPasswordChange(newPassword: String) {
        _uiState.value = _uiState.value.copy(password = newPassword)
    }

    fun login() {
        val current = _uiState.value

        if (current.email.isBlank() || current.password.isBlank()) {
            _uiState.value = current.copy(
                errorMessage = "Email i lozinka ne smeju biti prazni."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val response = userService.login(
                    LoginRequestDto(
                        email = current.email,
                        password = current.password
                    )
                )

                if (response.isSuccessful) {
                    prefsManager.saveJwtToken(response.body()!!.jwt)
                    prefsManager.saveUserId(response.body()!!.id)
                    prefsManager.saveUserRole(response.body()!!.role)
                    prefsManager.saveRefreshToken(response.body()!!.refreshToken)

                    val fcmToken = prefsManager.getFcmToken()
                    if (fcmToken != null) {
                        sendTokenToServer(fcmToken)
                    }
                    Log.d("", response.body()!!.jwt)
                    Log.d("", response.body()!!.id.toString())

                    Log.d("LOGIN", "📍 LOCATION TRACKING:")
                    try {
                        LocationManager.onUserLoggedIn(context)
                        Log.d("LOGIN", "  ✅ Location tracking pokrenut uspešno!")
                    } catch (e: Exception) {
                        Log.e("LOGIN", "  ⚠️ Greška pri pokretanju location tracking-a: ${e.message}")
                    }

                    if(response.body()!!.isBanned)
                    {
                        prefsManager.saveBan("yes");
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            isBanned = true
                        )
                    }
                    else {
                        prefsManager.saveBan("no");
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            profileCompleted = response.body()!!.profileCompleted
                        )
                    }



                } else if (response.code() == 401) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Pogrešan email ili lozinka."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Greška: ${response.code()}"
                    )
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Greška pri prijavi."
                )
            }
        }
    }
}
class LoginViewModelFactory(
    private val prefsManager: SharedPreferencesManager,
    private val context: Context
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(prefsManager, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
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
