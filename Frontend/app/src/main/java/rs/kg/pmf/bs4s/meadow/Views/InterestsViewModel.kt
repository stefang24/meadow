package rs.kg.pmf.bs4s.meadow.Views

import ApiService
import InterestItem
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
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
        val currentList = _allInterests.value ?: return
        val updatedList = currentList.map { item ->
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
                val currentInterests = _allInterests.value ?: return@launch
                val selected = currentInterests.filter { it.isSelected }
                apiService.updateInterests(
                    UpdateInterestDto(
                        id,
                        selected.map { interestItem -> interestItem.id }
                    )
                )
            } catch (e: Exception) {
                Log.e("InterestsViewModel", "Greška pri čuvanju interesa: ${e.message}")
            }
        }
    }

    private fun getIconForInterest(name: String, category: String): ImageVector {
        return when {
            // Akademski interesi
            category == "Akademski" -> when {
                name.contains("Programiranje", ignoreCase = true) ||
                        name.contains("Kod", ignoreCase = true) -> Icons.Outlined.Code

                name.contains("Matematika", ignoreCase = true) -> Icons.Outlined.Calculate

                name.contains("Fizika", ignoreCase = true) ||
                        name.contains("Hemija", ignoreCase = true) ||
                        name.contains("Biologija", ignoreCase = true) -> Icons.Outlined.Science

                name.contains("Psihologija", ignoreCase = true) -> Icons.Outlined.Psychology

                name.contains("Književnost", ignoreCase = true) ||
                        name.contains("Čitanje", ignoreCase = true) -> Icons.AutoMirrored.Outlined.MenuBook

                name.contains("Ekonomija", ignoreCase = true) ||
                        name.contains("Poslovanje", ignoreCase = true) -> Icons.Outlined.Business

                name.contains("Umetnost", ignoreCase = true) ||
                        name.contains("Dizajn", ignoreCase = true) -> Icons.Outlined.Palette

                name.contains("Jezici", ignoreCase = true) -> Icons.Outlined.Language

                name.contains("Istorija", ignoreCase = true) -> Icons.Outlined.Public

                else -> Icons.Outlined.School
            }

            // Stilovi učenja
            category == "Stil" -> when {
                name.contains("Kafić", ignoreCase = true) ||
                        name.contains("Kafa", ignoreCase = true) -> Icons.Outlined.Coffee

                name.contains("Biblioteka", ignoreCase = true) ||
                        name.contains("Tiho", ignoreCase = true) -> Icons.AutoMirrored.Outlined.MenuBook

                name.contains("Grupa", ignoreCase = true) ||
                        name.contains("Tim", ignoreCase = true) -> Icons.Outlined.Groups

                name.contains("Solo", ignoreCase = true) ||
                        name.contains("Sam", ignoreCase = true) -> Icons.Outlined.Person

                name.contains("Online", ignoreCase = true) ||
                        name.contains("Video", ignoreCase = true) -> Icons.Outlined.Videocam

                name.contains("Kreativno", ignoreCase = true) -> Icons.Outlined.Lightbulb

                name.contains("Muzika", ignoreCase = true) -> Icons.Outlined.MusicNote

                else -> Icons.Outlined.AutoStories
            }

            // Aktivnosti
            category == "Aktivnost" -> when {
                name.contains("Sport", ignoreCase = true) ||
                        name.contains("Fudbal", ignoreCase = true) ||
                        name.contains("Košarka", ignoreCase = true) -> Icons.Outlined.SportsSoccer

                name.contains("Fotografija", ignoreCase = true) ||
                        name.contains("Foto", ignoreCase = true) -> Icons.Outlined.CameraAlt

                name.contains("Muzika", ignoreCase = true) ||
                        name.contains("Sviranje", ignoreCase = true) -> Icons.Outlined.MusicNote

                name.contains("Ples", ignoreCase = true) -> Icons.Outlined.TheaterComedy

                name.contains("Putovanje", ignoreCase = true) ||
                        name.contains("Avantura", ignoreCase = true) -> Icons.Outlined.Explore

                name.contains("Kuvanje", ignoreCase = true) ||
                        name.contains("Hrana", ignoreCase = true) -> Icons.Outlined.Restaurant

                name.contains("Gaming", ignoreCase = true) ||
                        name.contains("Igrice", ignoreCase = true) -> Icons.Outlined.SportsEsports

                name.contains("Volontiranje", ignoreCase = true) -> Icons.Outlined.VolunteerActivism

                name.contains("Priroda", ignoreCase = true) ||
                        name.contains("Planinarenje", ignoreCase = true) -> Icons.Outlined.Hiking

                else -> Icons.Outlined.LocalActivity
            }

            else -> Icons.Outlined.Star
        }
    }

    fun getAllInterests(id: Long) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val user = apiService.getUserById(id)
                _allUserInterests.value = user.userInterests

                val interests = apiService.getAllInterests()
                val userInterestIds = _allUserInterests.value ?: emptyList()

                _allInterests.value = interests.map { interest ->
                    InterestItem(
                        id = interest.id,
                        label = interest.name,
                        icon = getIconForInterest(interest.name, interest.category), // Keep as fallback
                        iconUrl = interest.iconUrl, // ✅ ADDED: Pass iconUrl from backend
                        type = when(interest.category) {
                            // ✅ FIXED: Map category names correctly
                            "Akademska" -> InterestType.Akademski  // Changed from "Akademski"
                            "Aktivnost" -> InterestType.Aktivnost
                            "Stilovi" -> InterestType.Stil         // Changed from else
                            else -> InterestType.Akademski         // Fallback
                        },
                        isSelected = userInterestIds.contains(interest.id)
                    )
                }
            } catch (e: Exception) {
                Log.e("InterestsViewModel", "Greška pri učitavanju interesa: ${e.message}")
                _allInterests.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }
}