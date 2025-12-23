package rs.kg.pmf.bs4s.meadow.Views

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.ForgotPasswordRequestDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ForgotPasswordViewModel : ViewModel() {
    private val userService = RetrofitClient.serviceWithoutAuth

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState

    fun onEmailChange(newEmail: String) {
        _uiState.value = _uiState.value.copy(
            email = newEmail,
            errorMessage = null,
            successMessage = null
        )
    }

    fun sendResetEmail() {
        val current = _uiState.value

        if (current.email.isBlank()) {
            _uiState.value = current.copy(
                errorMessage = "Email ne sme biti prazan."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                successMessage = null
            )

            try {
                val response = userService.forgotPassword(
                    ForgotPasswordRequestDto(email = current.email)
                )

                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Ako nalog postoji, email sa uputstvom je poslat."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Greška pri slanju email-a."
                    )
                }
            } catch (e: Exception) {
                Log.e("ForgotPasswordError", "Greška: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Greška pri slanju zahteva."
                )
            }
        }
    }
}