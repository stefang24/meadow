package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import rs.kg.pmf.bs4s.meadow.models.*
import rs.kg.pmf.bs4s.meadow.Services.SearchService
import rs.kg.pmf.bs4s.meadow.Services.Lookups
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val PAGE_SIZE = 20

enum class FilterType {
    CITY,
    GENDER,
    STUDY_LEVEL,
    UNIVERSITY,
    FACULTY,
    INTEREST_NAME,
    ACTIVITY_TYPE
}

data class TypeaheadState(
    val results: List<InterestLookupDto> = emptyList(),
    val searchTerm: String = "",
    val currentPage: Int = 1,
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val hasMorePages: Boolean = true
)

data class FilterState(
    val searchTerm: String = "",
    val cities: Set<String> = emptySet(),
    val genders: Set<String> = emptySet(),
    val studyLevels: Set<String> = emptySet(),
    val universityIds: Set<Long> = emptySet(),
    val facultyNames: Set<String> = emptySet(),
    val interestNames: Set<String> = emptySet(),
    val activityTypes: Set<String> = emptySet()
) {
    fun toRequestDto(pageNumber: Int, pageSize: Int) = UserSearchRequestDto(
        searchTerm = searchTerm.ifBlank { null },
        cities = cities.toList().ifEmpty { null },
        genders = genders.toList().ifEmpty { null },
        studyLevels = studyLevels.toList().ifEmpty { null },
        universityIds = universityIds.toList().ifEmpty { null },
        facultyNames = facultyNames.toList().ifEmpty { null },
        interestNames = interestNames.toList().ifEmpty { null },
        activityTypes = activityTypes.toList().ifEmpty { null },
        pageNumber = pageNumber,
        pageSize = pageSize
    )
}

data class SearchUiState(
    val searchResults: List<UserSearchResponseDto> = emptyList(),
    val totalResults: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,

    val currentPage: Int = 1,
    val hasMorePages: Boolean = true,

    val currentFilters: FilterState = FilterState(),
    val pendingFilters: FilterState = FilterState()
)

class SearchViewModel(
    private val searchService: SearchService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState

    private val _interestTypeaheadState = MutableStateFlow(TypeaheadState())
    val interestTypeaheadState: StateFlow<TypeaheadState> = _interestTypeaheadState

    val lookupsState: StateFlow<Lookups> = searchService.lookups

    init {
        viewModelScope.launch {
            searchService.fetchAllLookups()
            searchUsers(resetPage = true)
        }
    }

    private fun searchUsers(resetPage: Boolean = false) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val filters = _uiState.value.currentFilters
            val nextPage = if (resetPage) 1 else _uiState.value.currentPage + 1

            val requestDto = filters.toRequestDto(nextPage, PAGE_SIZE)

            try {
                val response = searchService.searchUsers(requestDto)

                _uiState.update {
                    val newResults = if (resetPage) response.items else it.searchResults + response.items

                    it.copy(
                        searchResults = newResults,
                        totalResults = response.totalCount,
                        currentPage = response.currentPage,
                        hasMorePages = newResults.size < response.totalCount,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = "Greška pri pretrazi: ${e.message}",
                        isLoading = false
                    )
                }
            }
        }
    }

    fun loadNextPage() {
        if (!_uiState.value.isLoading && _uiState.value.hasMorePages) {
            searchUsers(resetPage = false)
        }
    }

    fun applyFilters() {
        _uiState.update {
            it.copy(currentFilters = it.pendingFilters)
        }
        searchUsers(resetPage = true)
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                pendingFilters = FilterState(),
                currentFilters = FilterState()
            )
        }
        searchUsers(resetPage = true)
    }

    fun updateSearchTerm(newSearchTerm: String) {
        _uiState.update { currentState ->
            currentState.copy(
                pendingFilters = currentState.pendingFilters.copy(searchTerm = newSearchTerm)
            )
        }
    }

    fun updatePendingFilter(type: FilterType, item: Any, isSelected: Boolean) {
        _uiState.update { currentState ->
            val pending = currentState.pendingFilters
            val newPending = when (type) {
                FilterType.CITY -> pending.copy(
                    cities = updateSet(pending.cities, item as String, isSelected)
                )
                FilterType.GENDER -> pending.copy(
                    genders = updateSet(pending.genders, item as String, isSelected)
                )
                FilterType.STUDY_LEVEL -> pending.copy(
                    studyLevels = updateSet(pending.studyLevels, item as String, isSelected)
                )
                FilterType.UNIVERSITY -> pending.copy(
                    universityIds = updateSet(pending.universityIds, item as Long, isSelected)
                )
                FilterType.FACULTY -> pending.copy(
                    facultyNames = updateSet(pending.facultyNames, item as String, isSelected)
                )
                FilterType.INTEREST_NAME -> pending.copy(
                    interestNames = updateSet(pending.interestNames, item as String, isSelected)
                )
                FilterType.ACTIVITY_TYPE -> pending.copy(
                    activityTypes = updateSet(pending.activityTypes, item as String, isSelected)
                )
            }
            currentState.copy(pendingFilters = newPending)
        }
    }

    private fun <T> updateSet(currentSet: Set<T>, item: T, isSelected: Boolean): Set<T> {
        return if (isSelected) {
            currentSet + item
        } else {
            currentSet - item
        }
    }

    fun searchInterests(newSearchTerm: String, resetPage: Boolean) {
        val currentTerm = _interestTypeaheadState.value.searchTerm

        val pageToLoad = if (resetPage) 1 else _interestTypeaheadState.value.currentPage + 1
        val finalSearchTerm = if (resetPage) newSearchTerm else currentTerm

        if (finalSearchTerm.isBlank() ||
            (_interestTypeaheadState.value.isLoading && !resetPage) ||
            (!_interestTypeaheadState.value.hasMorePages && !resetPage)) {
            return
        }

        viewModelScope.launch {
            _interestTypeaheadState.update {
                it.copy(isLoading = true, searchTerm = finalSearchTerm)
            }

            try {
                val response = searchService.searchInterests(
                    searchTerm = finalSearchTerm,
                    pageNumber = pageToLoad,
                    pageSize = PAGE_SIZE
                )

                _interestTypeaheadState.update { currentState ->
                    val newResults = if (resetPage) {
                        response.items
                    } else {
                        currentState.results + response.items
                    }

                    currentState.copy(
                        results = newResults,
                        totalCount = response.totalCount,
                        currentPage = response.currentPage,
                        hasMorePages = newResults.size < response.totalCount,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _interestTypeaheadState.update {
                    it.copy(isLoading = false, hasMorePages = false)
                }
            }
        }
    }

    fun clearInterestTypeahead() {
        _interestTypeaheadState.update { TypeaheadState() }
    }
}