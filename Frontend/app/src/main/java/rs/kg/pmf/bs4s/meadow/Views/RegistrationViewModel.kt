package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse
import rs.kg.pmf.bs4s.meadow.models.ErrorResponse
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import com.google.gson.Gson
import retrofit2.HttpException

class RegistrationViewModel(
    private val prefsManager: SharedPreferencesManager
) : ViewModel() {

    var email by mutableStateOf("")
    var password by mutableStateOf("")

    private val _loading = mutableStateOf(false)
    val loading: State<Boolean> = _loading

    private val _error = mutableStateOf<String?>(null)
    val error: State<String?> = _error

    private val _success = mutableStateOf<UserRegistrationResponse?>(null)
    val success: State<UserRegistrationResponse?> = _success

    private val _shouldNavigateToLogin = mutableStateOf(false)
    val shouldNavigateToLogin: State<Boolean> = _shouldNavigateToLogin

    private val userService = RetrofitClient.serviceWithoutAuth

    fun registerUser() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _success.value = null
            _shouldNavigateToLogin.value = false

            try {
                val request = UserRegistration(email = email.trim(), password = password)
                val response: UserRegistrationResponse = userService.insertUser(request)

                prefsManager.saveUserId(response.id)

                _success.value = response
                _error.value = null

            } catch (e: HttpException) {
                when (e.code()) {
                    409 -> {
                        // Email već postoji i verifikovan je
                        try {
                            val errorBody = e.response()?.errorBody()?.string()
                            val errorResponse = Gson().fromJson(errorBody, ErrorResponse::class.java)

                            _error.value = errorResponse.message

                            // Ako je action LOGIN_OR_RESET, setuj flag za navigaciju
                            if (errorResponse.action == "LOGIN_OR_RESET") {
                                _shouldNavigateToLogin.value = true
                            }
                        } catch (parseException: Exception) {
                            _error.value = "Email već postoji. Prijavite se."
                            _shouldNavigateToLogin.value = true
                        }
                    }
                    400 -> {
                        _error.value = "Nevažeći podaci. Proverite unos."
                    }
                    500 -> {
                        _error.value = "Greška na serveru. Pokušajte ponovo."
                    }
                    else -> {
                        _error.value = "Greška: ${e.message()}"
                    }
                }
                _success.value = null

            } catch (e: Exception) {
                _error.value = "Greška pri povezivanju: ${e.localizedMessage ?: "Nepoznata greška"}"
                _success.value = null

            } finally {
                _loading.value = false
            }
        }
    }

    fun dismissLoginDialog() {
        _shouldNavigateToLogin.value = false
    }
}