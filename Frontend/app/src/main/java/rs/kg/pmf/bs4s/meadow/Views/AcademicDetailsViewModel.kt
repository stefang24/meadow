package rs.kg.pmf.bs4s.meadow.Views

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.utils.ImageUtils
import rs.kg.pmf.bs4s.meadow.manager.LocationManager

data class University(val id: Int, val name: String)
data class Faculty(val id: Int, val name: String)
data class Program(val id: Int, val name: String)

class AcademicDetailsViewModel(
    private val sharedPreferencesManager: SharedPreferencesManager,
    private val context: Context
) : ViewModel() {

    val test = RetrofitClient.service
    private val _loading = mutableStateOf(false)
    val loading: State<Boolean> = _loading

    private val _error = mutableStateOf<String?>(null)
    val error: State<String?> = _error

    private val _uploadProgress = mutableStateOf(0f)
    val uploadProgress: State<Float> = _uploadProgress

    private val academicService = RetrofitClient.academicService
    private val userService = RetrofitClient.service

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

    val firstName = mutableStateOf("")
    val lastName = mutableStateOf("")

    val selectedCity = mutableStateOf<String?>(null)
    val selectedLevel = mutableStateOf<String?>(null)
    val selectedYear = mutableStateOf<String?>(null)
    val selectedGender = mutableStateOf<String?>(null)

    val selectedImageUri = mutableStateOf<Uri?>(null)

    init {
        fetchUniversities()
    }

    override fun onCleared() {
        super.onCleared()
        ImageUtils.clearTempFiles(context)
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

    fun selectImage(uri: Uri?) {
        if (uri != null) {
            if (!ImageUtils.isValidImage(context, uri, maxSizeMB = 10)) {
                _error.value = "Slika je prevelika. Maksimalna veličina je 10MB."
                return
            }
        }
        selectedImageUri.value = uri
        _error.value = null
    }

    // NOVE VALIDACIONE FUNKCIJE
    fun isValidName(name: String): Boolean {
        return name.length in 3..17 && name.all { it.isLetter() || it.isWhitespace() }
    }

    fun isFirstNameValid(): Boolean {
        return isValidName(firstName.value)
    }

    fun isLastNameValid(): Boolean {
        return isValidName(lastName.value)
    }

    fun submitAcademicDetails(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _uploadProgress.value = 0f

            try {
                when {
                    firstName.value.isBlank() -> {
                        _error.value = "Molimo unesite ime."
                        return@launch
                    }
                    !isFirstNameValid() -> {
                        _error.value = "Ime mora imati između 3 i 17 slova."
                        return@launch
                    }
                    lastName.value.isBlank() -> {
                        _error.value = "Molimo unesite prezime."
                        return@launch
                    }
                    !isLastNameValid() -> {
                        _error.value = "Prezime mora imati između 3 i 17 slova."
                        return@launch
                    }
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
                    selectedImageUri.value == null -> {
                        _error.value = "Molimo dodajte sliku."
                        return@launch
                    }
                }

                Log.d("DTO_SUBMIT", "╔════════════════════════════════════════════════")
                Log.d("DTO_SUBMIT", "📤 PODACI KOJI SE ŠALJU NA BACKEND:")
                Log.d("DTO_SUBMIT", "╠════════════════════════════════════════════════")
                Log.d("DTO_SUBMIT", "")
                Log.d("DTO_SUBMIT", "👤 LIČNI PODACI:")
                Log.d("DTO_SUBMIT", "  ├─ FirstName: ${firstName.value}")
                Log.d("DTO_SUBMIT", "  ├─ LastName: ${lastName.value}")
                Log.d("DTO_SUBMIT", "  ├─ City: ${selectedCity.value}")
                Log.d("DTO_SUBMIT", "  └─ Gender: ${selectedGender.value}")
                Log.d("DTO_SUBMIT", "")
                Log.d("DTO_SUBMIT", "🎓 AKADEMSKI PODACI:")
                Log.d("DTO_SUBMIT", "  ├─ University ID: ${selectedUniversity.value!!.id}")
                Log.d("DTO_SUBMIT", "  ├─ University Name: ${selectedUniversity.value!!.name}")
                Log.d("DTO_SUBMIT", "  ├─ Faculty ID: ${selectedFaculty.value!!.id}")
                Log.d("DTO_SUBMIT", "  ├─ Faculty Name: ${selectedFaculty.value!!.name}")
                Log.d("DTO_SUBMIT", "  ├─ Program ID: ${selectedProgram.value!!.id}")
                Log.d("DTO_SUBMIT", "  ├─ Program Name: ${selectedProgram.value!!.name}")
                Log.d("DTO_SUBMIT", "  ├─ Study Level: ${selectedLevel.value}")
                Log.d("DTO_SUBMIT", "  └─ Study Year: ${selectedYear.value}")
                Log.d("DTO_SUBMIT", "")

                selectedImageUri.value?.let { uri ->
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val originalSizeBytes = inputStream?.available() ?: 0
                        val originalSizeMB = originalSizeBytes / (1024.0 * 1024.0)
                        inputStream?.close()

                        val mimeType = ImageUtils.getMimeType(context, uri)

                        Log.d("DTO_SUBMIT", "📷 INFORMACIJE O SLICI (PRE KOMPRESIJE):")
                        Log.d("DTO_SUBMIT", "  ├─ URI: $uri")
                        Log.d("DTO_SUBMIT", "  ├─ MIME Type: $mimeType")
                        Log.d("DTO_SUBMIT", "  ├─ Originalna veličina: ${String.format("%.2f", originalSizeMB)} MB")
                        Log.d("DTO_SUBMIT", "  └─ Status: ✅ Spremna za kompresiju")
                    } catch (e: Exception) {
                        Log.e("DTO_SUBMIT", "  └─ Greška pri čitanju slike: ${e.message}")
                    }
                }
                Log.d("DTO_SUBMIT", "")

                Log.d("DTO_SUBMIT", "📋 DTO FORMAT (JSON):")
                Log.d("DTO_SUBMIT", "{")
                Log.d("DTO_SUBMIT", "  \"firstName\": \"${firstName.value}\",")
                Log.d("DTO_SUBMIT", "  \"lastName\": \"${lastName.value}\",")
                Log.d("DTO_SUBMIT", "  \"city\": \"${selectedCity.value}\",")
                Log.d("DTO_SUBMIT", "  \"gender\": \"${selectedGender.value}\",")
                Log.d("DTO_SUBMIT", "  \"studyLevel\": \"${selectedLevel.value}\",")
                Log.d("DTO_SUBMIT", "  \"universityId\": ${selectedUniversity.value!!.id},")
                Log.d("DTO_SUBMIT", "  \"facultyId\": ${selectedFaculty.value!!.id},")
                Log.d("DTO_SUBMIT", "  \"programId\": ${selectedProgram.value!!.id}")
                Log.d("DTO_SUBMIT", "}")
                Log.d("DTO_SUBMIT", "")
                Log.d("DTO_SUBMIT", "╚════════════════════════════════════════════════")

                _uploadProgress.value = 0.2f

                val firstNameBody = firstName.value.toRequestBody("text/plain".toMediaTypeOrNull())
                val lastNameBody = lastName.value.toRequestBody("text/plain".toMediaTypeOrNull())
                val cityBody = selectedCity.value!!.toRequestBody("text/plain".toMediaTypeOrNull())
                val genderBody = selectedGender.value!!.toRequestBody("text/plain".toMediaTypeOrNull())
                val studyLevelBody = selectedLevel.value!!.toRequestBody("text/plain".toMediaTypeOrNull())
                val universityIdBody = selectedUniversity.value!!.id.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val facultyIdBody = selectedFaculty.value!!.id.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val programIdBody = selectedProgram.value!!.id.toString().toRequestBody("text/plain".toMediaTypeOrNull())

                _uploadProgress.value = 0.4f

                val imagePart: MultipartBody.Part? = selectedImageUri.value?.let { uri ->
                    Log.d("DTO_SUBMIT", "🔄 Kompresovanje slike...")
                    val file = ImageUtils.uriToFileWithCompression(context, uri, compress = true)

                    file?.let {
                        val compressedSizeKB = it.length() / 1024
                        Log.d("DTO_SUBMIT", "✅ Slika kompresovana:")
                        Log.d("DTO_SUBMIT", "  ├─ Ime fajla: ${it.name}")
                        Log.d("DTO_SUBMIT", "  ├─ Veličina: ${compressedSizeKB}KB")
                        Log.d("DTO_SUBMIT", "  ├─ Putanja: ${it.absolutePath}")
                        Log.d("DTO_SUBMIT", "  └─ MIME type: image/jpeg")

                        val requestBody = it.asRequestBody("image/jpeg".toMediaTypeOrNull())
                        MultipartBody.Part.createFormData("image", it.name, requestBody)
                    } ?: run {
                        Log.e("DTO_SUBMIT", "❌ Neuspešna kompresija slike!")
                        null
                    }
                }

                if (imagePart == null) {
                    _error.value = "Greška pri obradi slike. Pokušajte ponovo."
                    Log.e("DTO_SUBMIT", "❌ Slika nije kreirana - prekid!")
                    return@launch
                }

                _uploadProgress.value = 0.6f

                Log.d("DTO_SUBMIT", "")
                Log.d("DTO_SUBMIT", "🚀 Slanje podataka na server...")
                Log.d("DTO_SUBMIT", "╔════════════════════════════════════════════════")

                val response = userService.submitAcademicDetails(
                    firstName = firstNameBody,
                    lastName = lastNameBody,
                    city = cityBody,
                    gender = genderBody,
                    studyLevel = studyLevelBody,
                    universityId = universityIdBody,
                    facultyId = facultyIdBody,
                    programId = programIdBody,
                    image = imagePart
                )

                _uploadProgress.value = 1.0f

                if (response.isSuccessful) {
                    val responseBody = response.body()

                    if (responseBody != null) {
                        sharedPreferencesManager.saveJwtToken(responseBody.jwtToken)
                        sharedPreferencesManager.saveRefreshToken(responseBody.refreshToken)

                        _error.value = null
                        Log.d("DTO_SUBMIT", "")
                        Log.d("DTO_SUBMIT", "✅ USPEŠNO POSLATO NA BACKEND!")
                        Log.d("DTO_SUBMIT", "  ├─ Status Code: ${response.code()}")
                        Log.d("DTO_SUBMIT", "  ├─ Profile Image: ${responseBody.profileImageUrl}")
                        Log.d("DTO_SUBMIT", "  ├─ JWT Token: ✅ Sačuvan")
                        Log.d("DTO_SUBMIT", "  └─ Refresh Token: ✅ Sačuvan")
                        Log.d("DTO_SUBMIT", "╚════════════════════════════════════════════════")

                        ImageUtils.clearTempFiles(context)

                        try {
                            LocationManager.onUserLoggedIn(context)
                            Log.d("DTO_SUBMIT", "  ✅ Location tracking pokrenut!")
                        } catch (e: Exception) {
                            Log.e("DTO_SUBMIT", "  ⚠️ Greška: ${e.message}")
                        }

                        onSuccess()
                    } else {
                        _error.value = "Greška: Backend nije vratio podatke."
                        Log.e("DTO_SUBMIT", "❌ Response body je null!")
                    }
                } else {
                    val errorBody = response.errorBody()?.string()

                    val errorMessage = try {
                        if (!errorBody.isNullOrEmpty()) {
                            val json = JSONObject(errorBody)
                            json.optString("message", "Nepoznata greška")
                        } else {
                            "Greška: ${response.code()} - ${response.message()}"
                        }
                    } catch (e: Exception) {
                        "Greška: ${response.code()} - ${response.message()}"
                    }

                    _error.value = errorMessage

                    Log.e("DTO_SUBMIT", "")
                    Log.e("DTO_SUBMIT", "❌ GREŠKA PRI SLANJU!")
                    Log.e("DTO_SUBMIT", "  ├─ Status Code: ${response.code()}")
                    Log.e("DTO_SUBMIT", "  ├─ Message: ${response.message()}")
                    Log.e("DTO_SUBMIT", "  ├─ Error Body: $errorBody")
                    Log.e("DTO_SUBMIT", "  └─ Parsed Message: $errorMessage")
                    Log.e("DTO_SUBMIT", "╚════════════════════════════════════════════════")
                }

            } catch (e: Exception) {
                _error.value = "Greška pri slanju akademskih podataka: ${e.localizedMessage}"
                Log.e("DTO_SUBMIT", "")
                Log.e("DTO_SUBMIT", "❌ EXCEPTION!")
                Log.e("DTO_SUBMIT", "  ├─ Type: ${e.javaClass.simpleName}")
                Log.e("DTO_SUBMIT", "  ├─ Message: ${e.message}")
                Log.e("DTO_SUBMIT", "  └─ Stack trace:", e)
                Log.e("DTO_SUBMIT", "╚════════════════════════════════════════════════")
            } finally {
                _loading.value = false
                _uploadProgress.value = 0f
            }
        }
    }

    fun isFormValid(): Boolean {
        return isFirstNameValid() &&
                isLastNameValid() &&
                selectedUniversity.value != null &&
                selectedFaculty.value != null &&
                selectedProgram.value != null &&
                selectedCity.value != null &&
                selectedLevel.value != null &&
                selectedYear.value != null &&
                selectedGender.value != null &&
                selectedImageUri.value != null
    }

    fun resetForm() {
        firstName.value = ""
        lastName.value = ""
        selectedUniversity.value = null
        selectedFaculty.value = null
        selectedProgram.value = null
        selectedCity.value = null
        selectedLevel.value = null
        selectedYear.value = null
        selectedGender.value = null
        selectedImageUri.value = null
        _searchQuery.value = ""
        _faculties.value = emptyList()
        _programs.value = emptyList()
        _error.value = null
        _uploadProgress.value = 0f

        ImageUtils.clearTempFiles(context)
    }
}