package rs.kg.pmf.bs4s.meadow.Views

import UserService
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// UI state za login
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedIn: Boolean = false
)

class LoginViewModel() : ViewModel() {

    private val userService: UserService

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    init {
        this.userService = rs.kg.pmf.bs4s.meadow.userService
    }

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
                // zavisi od apija
                val response = userService.login(current.email, current.password)

                // Ako je prošlo ok:
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoggedIn = true
                )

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
