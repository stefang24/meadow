package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.kg.pmf.bs4s.meadow.Services.SearchService

class SearchViewModelFactory(
    private val searchService: SearchService
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SearchViewModel(searchService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}