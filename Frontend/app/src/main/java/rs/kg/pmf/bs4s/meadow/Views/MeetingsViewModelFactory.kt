package rs.kg.pmf.bs4s.meadow.Views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.kg.pmf.bs4s.meadow.repository.MeetingsRepository

class MeetingsViewModelFactory(
    private val repository: MeetingsRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MeetingsViewModel(repository) as T
    }
}
