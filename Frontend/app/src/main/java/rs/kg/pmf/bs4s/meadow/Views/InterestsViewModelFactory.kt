package rs.kg.pmf.bs4s.meadow.Views

import ApiService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class InterestsViewModelFactory(
    private val apiService: ApiService
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InterestsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InterestsViewModel(apiService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}