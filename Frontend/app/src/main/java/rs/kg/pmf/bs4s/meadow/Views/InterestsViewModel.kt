package rs.kg.pmf.bs4s.meadow.Views

import InterestItem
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class InterestsViewModel : ViewModel() {

    private val _allInterests = MutableStateFlow(
        listOf(
            // Akademski
            InterestItem(
                1,
                "Matematika",
                Icons.AutoMirrored.Outlined.MenuBook,
                InterestType.ACADEMIC
            ),
            InterestItem(2, "Informatika", Icons.Outlined.Code, InterestType.ACADEMIC),
            InterestItem(3, "Biologija", Icons.Outlined.Science, InterestType.ACADEMIC),
            // Stilovi
            InterestItem(10, "Grupno učenje", Icons.Outlined.Psychology, InterestType.STYLE),
            InterestItem(11, "Samostalno učenje", Icons.Outlined.Lightbulb, InterestType.STYLE),
            InterestItem(12, "Kafica & Razgovor", Icons.Outlined.Coffee, InterestType.STYLE),
            // Aktivnosti
            InterestItem(20, "Sport", Icons.Outlined.SportsSoccer, InterestType.ACTIVITY),
            InterestItem(21, "Putovanja", Icons.Outlined.Public, InterestType.ACTIVITY),
            InterestItem(22, "Fotografija", Icons.Outlined.CameraAlt, InterestType.ACTIVITY),
        )
    )
    val allInterests: StateFlow<List<InterestItem>> = _allInterests

    fun toggleInterestSelection(itemId: Int) {
        val updatedList = _allInterests.value.map { item ->
            if (item.id == itemId) {
                item.copy(isSelected = !item.isSelected)
            } else {
                item
            }
        }
        _allInterests.value = updatedList
    }

    fun saveInterests() {
        // TODO: Implementirati poziv ka API-ju za čuvanje selekcije
        val selected = _allInterests.value.filter { it.isSelected }
        println("Sačuvano: ${selected.map { it.label }}")
    }
}