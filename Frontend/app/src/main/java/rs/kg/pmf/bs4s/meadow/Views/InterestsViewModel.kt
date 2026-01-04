package rs.kg.pmf.bs4s.meadow.Views

import ApiService
import InterestItem
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.components.InterestChip
import rs.kg.pmf.bs4s.meadow.models.Interest
import rs.kg.pmf.bs4s.meadow.models.UpdateInterestDto
import rs.kg.pmf.bs4s.meadow.pages.Login
import java.lang.Exception

class InterestsViewModel(private val apiService: ApiService) : ViewModel() {

    private val _allInterests = MutableStateFlow<List<InterestItem>?>(null)
    val allInterests: StateFlow<List<InterestItem>?> = _allInterests

    private val _allUserInterests = MutableStateFlow<List<Long>?>(null)
    val allUserInterests: StateFlow<List<Long>?> = _allUserInterests

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun toggleInterestSelection(itemId: Long) {
        val updatedList = _allInterests.value!!.map { item ->
            if (item.id == itemId) {
                item.copy(isSelected = !item.isSelected)
            } else {
                item
            }
        }
        _allInterests.value = updatedList
    }
    init {
        //getAllInterests()
    }
    fun saveInterests(id: Long) {
        viewModelScope.launch {
            try {
                val selected = _allInterests.value!!.filter { it.isSelected }
                apiService.updateInterests(
                    UpdateInterestDto(
                        id,
                        selected.map { interestItem -> interestItem.id })
                )
            } catch (e: Exception) {

            }
            finally {

            }
        }
    }

     fun getAllInterests(id: Long) {
         viewModelScope.launch {
             _isLoading.value = true
             _allUserInterests.value = apiService.getUserById(id).userInterests
             _allInterests.value = apiService.getAllInterests().map { interest ->
                 InterestItem(
                     interest.id,
                     interest.name,
                     Icons.Outlined.Code,
                     if (interest.category == "Akademski") InterestType.Akademski else if(interest.category == "Aktivnost") InterestType.Aktivnost else InterestType.Stil,
                     _allUserInterests.value!!.contains(interest.id)
                 );
             };
             _isLoading.value = false
         }
     }
}