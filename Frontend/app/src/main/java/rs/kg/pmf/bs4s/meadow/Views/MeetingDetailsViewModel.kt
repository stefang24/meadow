package rs.kg.pmf.bs4s.meadow.Views

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse
import rs.kg.pmf.bs4s.meadow.models.LookupDto

class MeetingDetailsViewModel(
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

    var actionSuccess by mutableStateOf<String?>(null)
        private set

    init {
        loadMeetingDetails()
        loadLookups()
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

    fun loadMeetingDetails() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val response = meetingsApi.getMeeting(meetingId)
                if (response.isSuccessful) {
                    meeting = response.body()
                } else {
                    error = "Sastanak nije pronađen"
                }
            } catch (e: Exception) {
                error = "Greška pri učitavanju: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    fun joinMeeting() {
        viewModelScope.launch {
            isLoading = true
            error = null
            actionSuccess = null
            try {
                val response = meetingsApi.joinMeeting(meetingId)
                if (response.isSuccessful) {
                    actionSuccess = "Uspešno ste se pridružili!"
                    loadMeetingDetails() // Refresh
                } else {
                    error = "Neuspešno pridruživanje"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    fun leaveMeeting() {
        viewModelScope.launch {
            isLoading = true
            error = null
            actionSuccess = null
            try {
                val response = meetingsApi.leaveMeeting(meetingId)
                if (response.isSuccessful) {
                    actionSuccess = "Napustili ste sastanak"
                    loadMeetingDetails() // Refresh
                } else {
                    error = "Neuspešno napuštanje"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    fun deleteMeeting(onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val response = meetingsApi.deleteMeeting(meetingId)
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    error = "Neuspešno brisanje"
                }
            } catch (e: Exception) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    fun getActivityName(id: Long): String {
        return activityTypes.find { it.id == id }?.name ?: "Nepoznato"
    }
}