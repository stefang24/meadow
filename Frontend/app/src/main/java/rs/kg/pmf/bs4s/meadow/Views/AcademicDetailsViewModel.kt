package rs.kg.pmf.bs4s.meadow.Views

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

data class University(val id: Int, val name: String)
data class Faculty(val id: Int, val name: String)
data class Program(val id: Int, val name: String)

class AcademicDetailsViewModel(private val sharedPreferencesManager: SharedPreferencesManager) : ViewModel() {

    val test = RetrofitClient.service
    private val _loading = mutableStateOf(false)
    val loading: State<Boolean> = _loading

    private val _error = mutableStateOf<String?>(null)
    val error: State<String?> = _error

    private val academicService = RetrofitClient.academicService

    private val _universities = MutableStateFlow<List<University>>(emptyList())
    private val _searchQuery = MutableStateFlow("")

    val filteredUniversities: StateFlow<List<University>> = combine(
        _universities,
        _searchQuery
    ) { list, query ->
        if (query.isEmpty()) {
            list
        } else {
            list.filter { it.name.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedUniversity = mutableStateOf<University?>(null)

    private val _faculties = MutableStateFlow<List<Faculty>>(emptyList())
    val faculties = _faculties.asStateFlow()
    val selectedFaculty = mutableStateOf<Faculty?>(null)
    val isLoadingFaculties = mutableStateOf(false)

    private val _programs = MutableStateFlow<List<Program>>(emptyList())
    val programs = _programs.asStateFlow()
    val selectedProgram = mutableStateOf<Program?>(null)
    val isLoadingPrograms = mutableStateOf(false)

    val selectedCity = mutableStateOf<String?>(null)
    val selectedLevel = mutableStateOf<String?>(null)
    val selectedYear = mutableStateOf<String?>(null)
    val selectedGender = mutableStateOf<String?>(null)

    init {
        fetchUniversities()
    }

    private fun fetchUniversities() {
        viewModelScope.launch {
            try {
                _loading.value = true
                val resultList = academicService.getUniversites()
                _universities.value = resultList
                _error.value = null
            } catch (e: Exception) {
                _error.value = "Neuspešno učitavanje univerziteta: ${e.message}"
                _universities.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }

    fun obrisijwt() {
        sharedPreferencesManager.clearAll()
    }

    fun testJwtCall() {
        viewModelScope.launch {
            try {
                val response = test.testJwt()
                Log.d("TEST_JWT", "✅ JWT OK")
            } catch (e: Exception) {
                Log.e("TEST_JWT", "❌ JWT FAIL", e)
            }
        }
    }

    fun onUniversityQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isEmpty() && selectedUniversity.value != null) {
            selectedUniversity.value = null
            selectedFaculty.value = null
            selectedProgram.value = null
            _faculties.value = emptyList()
            _programs.value = emptyList()
        }
    }

    fun selectUniversity(uni: University) {
        if (selectedUniversity.value?.id != uni.id) {
            selectedUniversity.value = uni

            selectedFaculty.value = null
            selectedProgram.value = null
            _faculties.value = emptyList()
            _programs.value = emptyList()

            _searchQuery.value = uni.name

            fetchFaculties(uni.id)
        }
    }

    private fun fetchFaculties(uniId: Int) {
        viewModelScope.launch {
            isLoadingFaculties.value = true
            _error.value = null
            try {
                val resultList = academicService.getFaculties(uniId)
                _faculties.value = resultList

                if (resultList.isEmpty()) {
                    _error.value = "Nema dostupnih fakulteta za izabrani univerzitet"
                }
            } catch (e: Exception) {
                _error.value = "Neuspešno učitavanje fakulteta: ${e.message}"
                _faculties.value = emptyList()
            } finally {
                isLoadingFaculties.value = false
            }
        }
    }

    fun selectFaculty(fac: Faculty) {
        if (selectedFaculty.value?.id != fac.id) {
            selectedFaculty.value = fac

            selectedProgram.value = null
            _programs.value = emptyList()

            fetchPrograms(fac.id)
        }
    }

    private fun fetchPrograms(facId: Int) {
        viewModelScope.launch {
            isLoadingPrograms.value = true
            _error.value = null
            try {
                val resultList = academicService.getPrograms(facultyId = facId)
                _programs.value = resultList

                if (resultList.isEmpty()) {
                    _error.value = "Nema dostupnih programa za izabrani fakultet"
                }
            } catch (e: Exception) {
                _error.value = "Neuspešno učitavanje programa: ${e.message}"
                _programs.value = emptyList()
            } finally {
                isLoadingPrograms.value = false
            }
        }
    }

    fun selectProgram(prog: Program) {
        selectedProgram.value = prog
        _error.value = null
    }

    fun submitAcademicDetails() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null

            try {
                when {
                    selectedUniversity.value == null -> {
                        _error.value = "Molimo izaberite univerzitet."
                        return@launch
                    }
                    selectedFaculty.value == null -> {
                        _error.value = "Molimo izaberite fakultet."
                        return@launch
                    }
                    selectedProgram.value == null -> {
                        _error.value = "Molimo izaberite program."
                        return@launch
                    }
                    selectedCity.value == null -> {
                        _error.value = "Molimo izaberite grad."
                        return@launch
                    }
                    selectedLevel.value == null -> {
                        _error.value = "Molimo izaberite nivo studija."
                        return@launch
                    }
                    selectedYear.value == null -> {
                        _error.value = "Molimo izaberite godinu studija."
                        return@launch
                    }
                    selectedGender.value == null -> {
                        _error.value = "Molimo izaberite pol."
                        return@launch
                    }
                }

                delay(300)

                _error.value = null
                Log.d("ACADEMIC_SUBMIT", "Successfully submitted academic details")

            } catch (e: Exception) {
                _error.value = "Greška pri slanju akademskih podataka: ${e.message}"
                Log.e("ACADEMIC_SUBMIT", "Error submitting academic details", e)
            } finally {
                _loading.value = false
            }
        }
    }

    fun isFormValid(): Boolean {
        return selectedUniversity.value != null &&
                selectedFaculty.value != null &&
                selectedProgram.value != null &&
                selectedCity.value != null &&
                selectedLevel.value != null &&
                selectedYear.value != null &&
                selectedGender.value != null
    }

    fun resetForm() {
        selectedUniversity.value = null
        selectedFaculty.value = null
        selectedProgram.value = null
        selectedCity.value = null
        selectedLevel.value = null
        selectedYear.value = null
        selectedGender.value = null
        _searchQuery.value = ""
        _faculties.value = emptyList()
        _programs.value = emptyList()
        _error.value = null
    }
}