package rs.kg.pmf.bs4s.meadow.Views

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest
import rs.kg.pmf.bs4s.meadow.models.Interest
import rs.kg.pmf.bs4s.meadow.models.LookupDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

class CreateMeetingViewModel(
    private val meetingsApi: MeetingsApi,
    private val lookupApi: LookupApi
) : ViewModel() {

    private val apiService = RetrofitClient.apiService
    var activityTypes by mutableStateOf<List<LookupDto>>(emptyList())
        private set

    var interests by mutableStateOf<List<Interest>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var createdMeetingId by mutableStateOf<Long?>(null)
        private set

    init {
        loadLookups()
    }

    private fun loadLookups() {
        viewModelScope.launch {
            try {
                interests = apiService.getAllInterests()
            } catch (e: Exception) {
                error = "Greška pri učitavanju podataka"
            }
        }
    }

    fun createMeeting(request: CreateMeetingRequest) {
        viewModelScope.launch {
            isLoading = true
            error = null

            try {
                val response = meetingsApi.createMeeting(request)
                if (response.isSuccessful) {
                    createdMeetingId = response.body()?.meetingId
                } else {
                    error = "Neuspešno kreiranje sastanka"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }
}