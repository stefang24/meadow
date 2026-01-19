package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi

class CreateMeetingViewModelFactory(
    private val meetingsApi: MeetingsApi,
    private val lookupApi: LookupApi
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CreateMeetingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CreateMeetingViewModel(meetingsApi, lookupApi) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}