package rs.kg.pmf.bs4s.meadow.Views

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.pages.MeetingUiModel
import rs.kg.pmf.bs4s.meadow.repository.MeetingsRepository

class MeetingsViewModel(
    private val repository: MeetingsRepository
) : ViewModel() {

    private val _meetings = mutableStateOf<List<MeetingUiModel>>(emptyList())
    val meetings: State<List<MeetingUiModel>> = _meetings

    init {
        loadMeetings()
    }

    private fun loadMeetings() {
        viewModelScope.launch {
            _meetings.value = repository.getMeetings()
        }
    }
}
