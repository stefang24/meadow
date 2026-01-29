package rs.kg.pmf.bs4s.meadow.Services

import rs.kg.pmf.bs4s.meadow.models.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

data class Lookups(
    val universities: List<LookupDto> = emptyList(),
    val faculties: List<LookupDto> = emptyList(),
    val cities: List<String> = emptyList(),
    val studyLevels: List<String> = emptyList(),
    val genders: List<String> = emptyList()
)

class SearchService(
) {
    var userSearchApi : UserSearchApi = RetrofitClient.userSearchApi
    var lookupApi : LookupApi = RetrofitClient.lookupApi
    private val _lookups = MutableStateFlow(Lookups())
    val lookups: StateFlow<Lookups> = _lookups.asStateFlow()

    suspend fun fetchAllLookups() {
        if (_lookups.value.universities.isEmpty()) {
            try {
                // Hardkodovana lista gradova
                val hardcodedCities = listOf(
                    "Beograd",
                    "Novi Sad",
                    "Kragujevac",
                    "Niš",
                    "Subotica"
                )

                _lookups.update {
                    it.copy(
                        universities = lookupApi.getUniversities(),
                        faculties = lookupApi.getFaculties(),
                        cities = hardcodedCities,
                        studyLevels = lookupApi.getStudyLevels(),
                        genders = lookupApi.getGenders()
                    )
                }
            } catch (e: Exception) {
                println("Error fetching lookups: ${e.message}")
            }
        }
    }

    suspend fun searchUsers(request: UserSearchRequestDto): PaginationResponse<UserSearchResponseDto> {
        return userSearchApi.searchUsers(
            searchTerm = request.searchTerm?.takeIf { it.isNotBlank() },
            cities = request.cities?.takeIf { it.isNotEmpty() },
            genders = request.genders?.takeIf { it.isNotEmpty() },
            studyLevels = request.studyLevels?.takeIf { it.isNotEmpty() },
            universityIds = request.universityIds?.takeIf { it.isNotEmpty() },
            facultyNames = request.facultyNames?.takeIf { it.isNotEmpty() },
            interestNames = request.interestNames?.takeIf { it.isNotEmpty() },
            activityTypes = request.activityTypes?.takeIf { it.isNotEmpty() },
            pageNumber = request.pageNumber,
            pageSize = request.pageSize
        )
    }

    suspend fun searchInterests(
        searchTerm: String,
        pageNumber: Int,
        pageSize: Int
    ): PaginationResponse<InterestLookupDto> {
        return lookupApi.searchInterests(searchTerm, pageNumber, pageSize)
    }
}