package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.kg.pmf.bs4s.meadow.Services.RecommendationService

class HomeViewModelFactory(
    private val recommendationService: RecommendationService
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(recommendationService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}