package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi

class MeetingDetailsViewModelFactory(
    private val meetingsApi: MeetingsApi,
    private val lookupApi: LookupApi,
    private val meetingId: Long
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeetingDetailsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeetingDetailsViewModel(meetingsApi, lookupApi, meetingId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}