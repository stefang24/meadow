package rs.kg.pmf.bs4s.meadow.Views
import android.util.Log
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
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

class AcademicDetailsViewModel(private val academicService: AcademicService, private val sharedPreferencesManager: SharedPreferencesManager) : ViewModel() {

    public val test= RetrofitClient.service
    private val _loading = mutableStateOf(false)
    val loading: State<Boolean> = _loading

    private val _error = mutableStateOf<String?>(null)
    val error: State<String?> = _error


    private val _universities = MutableStateFlow<List<University>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val filteredUniversities: StateFlow<List<University>> = combine(_universities, _searchQuery) { list, query ->
        if (query.isEmpty()) list else list.filter { it.name.contains(query, ignoreCase = true) }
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
            try{
                _loading.value = true
                val resultList =academicService.getUniversites()
                _universities.value=resultList
                _error.value=null
            }
            catch (e : Exception){
                _error.value = "Neuspešno učitavanje univerziteta: ${e.message}"
                _universities.value = emptyList()
            }
            finally {
                _loading.value = false
            }
        }
    }
    fun obrisijwt(){
        sharedPreferencesManager.clearAll();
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
    }

    // 1. KORAK: Izabran Univerzitet -> Učitaj Fakultete
    fun selectUniversity(uni: University) {
        selectedUniversity.value = uni

        // Resetovanje zavisnih polja i listi
        selectedFaculty.value = null
        selectedProgram.value = null
        _faculties.value = emptyList()
        _programs.value = emptyList()

        _searchQuery.value = uni.name // Ažurira TextField vrednost

        fetchFaculties(uni.id)
    }

    private fun fetchFaculties(uniId: Int) {
        viewModelScope.launch {
            isLoadingFaculties.value = true
            try{
                val resultList=academicService.getFaculties(uniId)
                _faculties.value= resultList
                _error.value=null
            }
            catch (e : Exception){
                _error.value=e.message
                _faculties.value=emptyList()
            }
            finally {
                isLoadingFaculties.value = false
            }
        }
    }

    fun selectFaculty(fac: Faculty) {
        selectedFaculty.value = fac

        selectedProgram.value = null
        _programs.value = emptyList()

        fetchPrograms(fac.id)
    }

    private fun fetchPrograms(facId: Int) {
        viewModelScope.launch {
            isLoadingPrograms.value = true
            try {
                val resultList = academicService.getPrograms(facultyId = facId)

                _programs.value = resultList
                _error.value = null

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
    }

fun submitAcademicDetails() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            try {
                if (selectedUniversity.value == null) {
                    _error.value = "Molimo izaberite univerzitet."
                    return@launch
                }
                if (selectedFaculty.value == null) {
                    _error.value = "Molimo izaberite fakultet."
                    return@launch
                }
                if (selectedProgram.value == null) {
                    _error.value = "Molimo izaberite program."
                    return@launch
                }


                delay(300) // kratko čekanje da se vidi loading

                _error.value = null

            } catch (e: Exception) {
                _error.value = "Greška pri slanju akademskih podataka: ${e.message}"
            } finally {
                _loading.value = false
            }
        }
    }
}