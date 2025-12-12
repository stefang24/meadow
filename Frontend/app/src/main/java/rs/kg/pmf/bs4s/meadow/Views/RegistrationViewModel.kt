package rs.kg.pmf.bs4s.meadow.Views
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
class RegistrationViewModel(
    private val apiService: ApiService // dependency injection
    private val userService: UserService, private val prefsManager: SharedPreferencesManager // dependency injection
) : ViewModel() {

    var email by mutableStateOf("")
    var password by mutableStateOf("")

    private val _loading = mutableStateOf(false)
    val loading: State<Boolean> = _loading

    private val _error = mutableStateOf<String?>(null)
    val error: State<String?> = _error

    private val _success = mutableStateOf<UserRegistrationResponse?>(null)
    val success: State<UserRegistrationResponse?> = _success

    fun registerUser() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val request = UserRegistration(email = email, password = password)
                val response: UserRegistrationResponse = apiService.insertUser(request)
                val response: UserRegistrationResponse = userService.insertUser(request)

                prefsManager.saveUserId(response.id)

                _success.value = response
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message
                _success.value = null
            } finally {
                _loading.value = false
            }
        }
    }
}
