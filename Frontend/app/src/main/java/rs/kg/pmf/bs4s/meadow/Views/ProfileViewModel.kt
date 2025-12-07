package rs.kg.pmf.bs4s.meadow.Views

import UserService
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.User
import rs.kg.pmf.bs4s.meadow.models.UserProfileDto

class ProfileViewModel(

) : ViewModel() {

    private val userService: UserService
    private val _userProfile = MutableStateFlow<UserProfileDto?>(null)
    val userProfile: StateFlow<UserProfileDto?> = _userProfile

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val TEST_USER_ID = 1

    init {
        this.userService = rs.kg.pmf.bs4s.meadow.userService;
        fetchUserProfile()
    }

    fun fetchUserProfile() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val user = userService.getUserById(userId = TEST_USER_ID)
                _userProfile.value = user
            } catch (e: Exception) {
                Log.e("ProfileError", "Mrežna/API greška pri dohvatanju usera: ${e.message}", e)
                _userProfile.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }
    fun updateProfile(userProfileDto: UserProfileDto) {
        viewModelScope.launch {
            try {
                val res = userService.updateProfile(userProfileDto);
            } catch (e: Exception) {

            }
        }
    }
}