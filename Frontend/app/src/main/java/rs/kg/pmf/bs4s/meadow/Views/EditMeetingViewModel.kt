package rs.kg.pmf.bs4s.meadow.Views

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.models.UpdateMeetingRequest
import rs.kg.pmf.bs4s.meadow.models.LookupDto
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse

class EditMeetingViewModel(
    private val meetingsApi: MeetingsApi,
    private val lookupApi: LookupApi,
    private val meetingId: Long
) : ViewModel() {

    var meeting by mutableStateOf<MeetingResponse?>(null)
        private set

    var activityTypes by mutableStateOf<List<LookupDto>>(emptyList())
        private set

    var interests by mutableStateOf<List<LookupDto>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var updateSuccess by mutableStateOf(false)
        private set

    init {
        loadMeetingData()
        loadLookups()
    }

    private fun loadMeetingData() {
        viewModelScope.launch {
            isLoading = true
            try {
                val response = meetingsApi.getMeeting(meetingId)
                if (response.isSuccessful) {
                    meeting = response.body()
                } else {
                    error = "Greška pri učitavanju sastanka"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    private fun loadLookups() {
        viewModelScope.launch {
            try {
                activityTypes = lookupApi.getActivityTypes()
                interests = lookupApi.getInterestsSimple()
            } catch (e: Exception) {
                // Lookup errors are not critical
            }
        }
    }

    fun updateMeeting(request: UpdateMeetingRequest) {
        viewModelScope.launch {
            isLoading = true
            error = null
            updateSuccess = false

            try {
                val response = meetingsApi.updateMeeting(meetingId, request)
                if (response.isSuccessful) {
                    updateSuccess = true
                } else {
                    error = "Neuspešno ažuriranje sastanka"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }
}