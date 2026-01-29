package rs.kg.pmf.bs4s.meadow.Views

import ApiService
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.models.*
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

// ============================================================================
// MEETINGS LIST VIEW MODEL
// ============================================================================

class MeetingsListViewModel(
    private val meetingsApi: MeetingsApi
) : ViewModel() {

    private val _uiState = mutableStateOf(MeetingUiState())
    val uiState: State<MeetingUiState> = _uiState

    private val _selectedTab = mutableStateOf(0) // 0=Public, 1=My, 2=Joined
    val selectedTab: State<Int> = _selectedTab

    init {
        loadMeetings()
    }

    fun selectTab(tab: Int) {
        _selectedTab.value = tab
        loadMeetings()
    }

    fun loadMeetings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = when (_selectedTab.value) {
                    0 -> meetingsApi.getPublicMeetings()
                    1 -> meetingsApi.getMyMeetings()
                    2 -> meetingsApi.getJoinedMeetings()
                    else -> meetingsApi.getPublicMeetings()
                }

                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        meetings = response.body()!!,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingsListVM", "Error loading meetings", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška pri učitavanju sastanaka"
                )
            }
        }
    }

    fun refresh() = loadMeetings()
}

class MeetingsListViewModelFactory(
    private val meetingsApi: MeetingsApi
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeetingsListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeetingsListViewModel(meetingsApi) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// ============================================================================
// CREATE MEETING VIEW MODEL
// ============================================================================

class CreateMeetingViewModel(
    private val meetingsApi: MeetingsApi,
    private val apiService: ApiService
) : ViewModel() {

    private val _uiState = mutableStateOf(CreateMeetingUiState())
    val uiState: State<CreateMeetingUiState> = _uiState

    init {
        loadInterests()
    }

    private fun loadInterests() {
        viewModelScope.launch {
            try {
                val interests = apiService.getAllInterests()
                _uiState.value = _uiState.value.copy(
                    interests = interests
                )
            } catch (e: Exception) {
                Log.e("CreateMeetingVM", "Error loading interests", e)
            }
        }
    }

    fun getMatchedUsers(request: CreateMeetingRequest) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingMatches = true)
            try {
                val response = meetingsApi.getMatchedUsers(request)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        loadingMatches = false,
                        matchedUsers = response.body()!!,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        loadingMatches = false,
                        error = "Greška pri pretraživanju korisnika"
                    )
                }
            } catch (e: Exception) {
                Log.e("CreateMeetingVM", "Error getting matched users", e)
                _uiState.value = _uiState.value.copy(
                    loadingMatches = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }

    fun createMeeting(request: CreateMeetingRequest) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = meetingsApi.createMeeting(request)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        createdMeetingId = response.body()!!.meetingId,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška pri kreiranju: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.e("CreateMeetingVM", "Error creating meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška pri kreiranju sastanka"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearCreatedId() {
        _uiState.value = _uiState.value.copy(createdMeetingId = null)
    }
}

class CreateMeetingViewModelFactory(
    private val meetingsApi: MeetingsApi,
    private val apiService: ApiService
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CreateMeetingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CreateMeetingViewModel(meetingsApi, apiService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// ============================================================================
// MEETING DETAILS VIEW MODEL
// ============================================================================

class MeetingDetailsViewModel(
    private val meetingsApi: MeetingsApi,
    private val meetingId: Long
) : ViewModel() {

    private val _uiState = mutableStateOf(MeetingDetailsUiState())
    val uiState: State<MeetingDetailsUiState> = _uiState

    init {
        loadMeetingDetails()
    }

    // ✅ ADDED: Public function to reload meeting details
    fun reloadMeetingDetails() {
        loadMeetingDetails()
    }

    private fun loadMeetingDetails() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = meetingsApi.getMeetingById(meetingId)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        meeting = response.body()!!,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingDetailsVM", "Error loading meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška pri učitavanju"
                )
            }
        }
    }

    fun joinMeeting() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = meetingsApi.joinMeeting(meetingId)
                if (response.isSuccessful) {
                    // ✅ FIXED: Refresh meeting details after joining
                    loadMeetingDetails()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        actionSuccess = "Uspešno ste se pridružili!"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = response.message() ?: "Greška"
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingDetailsVM", "Error joining meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }

    fun leaveMeeting() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = meetingsApi.leaveMeeting(meetingId)
                if (response.isSuccessful) {
                    // ✅ FIXED: Refresh meeting details after leaving
                    loadMeetingDetails()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        actionSuccess = "Napustili ste sastanak"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = response.message() ?: "Greška"
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingDetailsVM", "Error leaving meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }

    fun kickUser(userId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = meetingsApi.kickUser(meetingId, userId)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        actionSuccess = "Korisnik je uspešno uklonjen"
                    )
                    loadMeetingDetails()
                } else {
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) {
                            val json = JSONObject(errorBody)
                            json.optString("message", "Greška pri uklanjanju korisnika")
                        } else {
                            "Greška: ${response.code()}"
                        }
                    } catch (e: Exception) {
                        "Greška: ${response.code()}"
                    }

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingDetailsVM", "Error kicking user", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška pri uklanjanju korisnika"
                )
            }
        }
    }

    fun deleteMeeting(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = meetingsApi.deleteMeeting(meetingId)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        deleted = true
                    )
                    onSuccess()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška pri brisanju"
                    )
                }
            } catch (e: Exception) {
                Log.e("MeetingDetailsVM", "Error deleting meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, actionSuccess = null)
    }
}

class MeetingDetailsViewModelFactory(
    private val meetingsApi: MeetingsApi,
    private val meetingId: Long
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeetingDetailsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeetingDetailsViewModel(meetingsApi, meetingId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// ============================================================================
// EDIT MEETING VIEW MODEL
// ============================================================================

class EditMeetingViewModel(
    private val meetingsApi: MeetingsApi,
    private val apiService: ApiService,
    private val meetingId: Long
) : ViewModel() {

    private val _uiState = mutableStateOf(CreateMeetingUiState())
    val uiState: State<CreateMeetingUiState> = _uiState

    private val _meeting = mutableStateOf<MeetingResponse?>(null)
    val meeting: State<MeetingResponse?> = _meeting

    private val _updateSuccess = mutableStateOf(false)
    val updateSuccess: State<Boolean> = _updateSuccess

    init {
        loadMeetingAndInterests()
    }

    private fun loadMeetingAndInterests() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                // Load meeting details
                val meetingResponse = meetingsApi.getMeetingById(meetingId)
                if (meetingResponse.isSuccessful && meetingResponse.body() != null) {
                    _meeting.value = meetingResponse.body()
                }

                // Load interests
                val interests = apiService.getAllInterests()
                _uiState.value = _uiState.value.copy(
                    interests = interests,
                    isLoading = false
                )
            } catch (e: Exception) {
                Log.e("EditMeetingVM", "Error loading data", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun updateMeeting(request: UpdateMeetingRequest) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = meetingsApi.updateMeeting(meetingId, request)
                if (response.isSuccessful) {
                    _updateSuccess.value = true
                    _uiState.value = _uiState.value.copy(isLoading = false)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška pri izmeni"
                    )
                }
            } catch (e: Exception) {
                Log.e("EditMeetingVM", "Error updating meeting", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }
}

class EditMeetingViewModelFactory(
    private val meetingsApi: MeetingsApi,
    private val apiService: ApiService,
    private val meetingId: Long
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditMeetingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EditMeetingViewModel(meetingsApi, apiService, meetingId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// ============================================================================
// INVITATIONS VIEW MODEL
// ============================================================================

class InvitationsViewModel(
    private val meetingsApi: MeetingsApi
) : ViewModel() {

    private val _uiState = mutableStateOf(InvitationsUiState())
    val uiState: State<InvitationsUiState> = _uiState

    init {
        loadInvitations()
    }

    fun loadInvitations() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = meetingsApi.getMyInvitations()
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        invitations = response.body()!!,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Greška: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                Log.e("InvitationsVM", "Error loading invitations", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Greška"
                )
            }
        }
    }

    fun respondToInvitation(invitationId: Long, accept: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val request = RespondToInvitationRequest(
                    response = if (accept) "Accepted" else "Declined"
                )
                val response = meetingsApi.respondToInvitation(invitationId, request)

                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        success = if (accept) "Pozivnica prihvaćena!" else "Pozivnica odbijena"
                    )
                    loadInvitations() // Refresh list
                } else {
                    // ✅ FIXED: Parse error response body for specific errors
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) {
                            val json = JSONObject(errorBody)
                            when {
                                json.has("reason") && json.getString("reason") == "meeting_full" -> {
                                    json.optString("message", "Sastanak je trenutno popunjen")
                                }
                                json.has("reason") && json.getString("reason") == "meeting_deleted" -> {  // ← ADD THIS
                                    json.optString("message", "Ovaj sastanak je obrisan od strane kreatora")
                                }
                                json.has("message") -> json.getString("message")
                                else -> "Greška pri obradi pozivnice"
                            }
                        } else {
                            "Greška: ${response.code()}"
                        }
                    } catch (e: Exception) {
                        Log.e("InvitationsVM", "Error parsing error response", e)
                        "Greška: ${response.code()}"
                    }

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                    loadInvitations() // Refresh to show updated status
                }
            } catch (e: Exception) {
                Log.e("InvitationsVM", "Error responding to invitation", e)
                val errorMessage = when (e) {
                    is java.io.IOException -> "Nema internet konekcije"
                    else -> e.message ?: "Greška"
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = errorMessage
                )
            }
        }
    }

    fun ignoreInvitation(inv: Long)
    {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = meetingsApi.ignoreInvitation(
                    inv
                )
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        success = "Pozivnica ignorisana"
                    )
                    loadInvitations()
                } else {
                    val errorMessage = "Neuspešno ignorisanje pozivnice"
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                    loadInvitations()
                }
            } catch (e: Exception) {

            } finally {
                val errorMessage = "Neuspešno ignorisanje pozivnice"
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = errorMessage
                )
                loadInvitations()
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, success = null)
    }
}

class InvitationsViewModelFactory(
    private val meetingsApi: MeetingsApi
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InvitationsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InvitationsViewModel(meetingsApi) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}