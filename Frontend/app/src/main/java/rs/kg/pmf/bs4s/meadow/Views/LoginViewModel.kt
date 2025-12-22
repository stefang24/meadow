package rs.kg.pmf.bs4s.meadow.Views

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.LoginRequestDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedIn: Boolean = false
)

class LoginViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = SharedPreferencesManager(app.applicationContext)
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
                    val body = response.body()

                    val jwt = body?.jwtToken
                    val refresh = body?.refreshToken

                    if (jwt.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = "Login uspeo, ali token nije stigao."
                        )
                        return@launch
                    }

                    prefs.saveJwtToken(jwt)

                    if (!refresh.isNullOrBlank()) {
                        prefs.saveRefreshToken(refresh)
                    } else {
                        prefs.clearRefreshToken()
                    }


                    Log.d("LoginSuccess", "JWT: $jwt")

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isLoggedIn = true,
                        errorMessage = null
                    )
                }

                else if (response.code() == 401) {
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
                Log.e("LoginError", "Greška pri loginu: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Greška pri prijavi. Pokušajte ponovo."
                )
            }
        }
    }
}

class LoginViewModelFactory(
    private val prefsManager: SharedPreferencesManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(prefsManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}