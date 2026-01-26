package rs.kg.pmf.bs4s.meadow.Views

import ApiService
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import rs.kg.pmf.bs4s.meadow.models.ChangePasswordDto
import rs.kg.pmf.bs4s.meadow.models.Faculty
import rs.kg.pmf.bs4s.meadow.models.FacultyStudyProgram
import rs.kg.pmf.bs4s.meadow.models.Interest
import rs.kg.pmf.bs4s.meadow.models.StudyProgram
import rs.kg.pmf.bs4s.meadow.models.University
import rs.kg.pmf.bs4s.meadow.models.UserProfileDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import java.io.File
import java.io.FileOutputStream

class ApiViewModel(

) : ViewModel() {

    private val apiService = RetrofitClient.apiService

    private val _userProfile = MutableStateFlow<UserProfileDto?>(null)
    val userProfile: StateFlow<UserProfileDto?> = _userProfile

    private val _universities = MutableStateFlow<List<University>>(emptyList())
    val universities: StateFlow<List<University>> = _universities

    private val _faculties = MutableStateFlow<List<Faculty>>(emptyList())
    val faculties: StateFlow<List<Faculty>> = _faculties

    private val _programs = MutableStateFlow<List<StudyProgram>>(emptyList())
    val programs: StateFlow<List<StudyProgram>> = _programs

    private val _facultyPrograms = MutableStateFlow<List<FacultyStudyProgram>>(emptyList())

    val facultyPrograms: StateFlow<List<FacultyStudyProgram>> = _facultyPrograms

    private val _interests = MutableStateFlow<List<Interest>>(emptyList())

    val interests: StateFlow<List<Interest>> = _interests

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isLoadingDetails = MutableStateFlow(true)
    val isLoadingDetails: StateFlow<Boolean> = _isLoadingDetails

    private val _isUploadingImage = MutableStateFlow(false)
    val isUploadingImage: StateFlow<Boolean> = _isUploadingImage

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError

    init {
        getAllDetails()
    }

    fun fetchUserProfile(id: Long) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val user = apiService.getUserById(userId = id)
                _userProfile.value = user
            } catch (e: Exception) {
                Log.e("ProfileError", "Mrežna/API greška pri dohvatanju usera: ${e.message}", e)
                _userProfile.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateProfile(userProfileDto: UserProfileDto) {
        viewModelScope.launch {
            try {
                val res = apiService.updateProfile(userProfileDto);

            } catch (e: Exception) {

            }
            finally {
                fetchUserProfile(userProfileDto.id)
            }
        }
    }

    fun getAllDetails() {
        viewModelScope.launch {
            _isLoadingDetails.value = true
            try {
                val fac = apiService.getAllFaculties()
                _faculties.value = fac
                val uni = apiService.getAllUniversities()
                _universities.value = uni
                val prog = apiService.getAllStudyPrograms()
                _programs.value = prog
                val facProgs = apiService.getAllFacultyStudyPrograms()
                _facultyPrograms.value = facProgs
                _interests.value = apiService.getAllInterests()

            } catch (e: Exception) {

            }
            finally {
                _isLoadingDetails.value = false
            }
        }
    }

    fun updateProfileImage(context: Context, uri: Uri?) {
        viewModelScope.launch {
            _isUploadingImage.value = true
            _uploadError.value = null

            try {
                if(uri != null) {
                    val filePart = createMultipart(context, uri)
                    val newPath = apiService.uploadProfileImage(userProfile.value!!.id, filePart).string()

                    val updatedUserDto = userProfile.value?.copy(picture = newPath)
                    if (updatedUserDto != null) {
                        _userProfile.value = updatedUserDto
                    }
                }
            } catch (e: Exception) {
                Log.e("Upload", "Greška pri uploadu: ${e.message}", e)
                _uploadError.value = "Greška pri uploadovanju slike: ${e.message}"
            } finally {
                _isUploadingImage.value = false
            }
        }
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun createMultipart(context: Context, uri: Uri): MultipartBody.Part {
        val fileName = getFileName(context, uri) ?: "temp_image.jpg"

        val tempFile = File(context.cacheDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            FileOutputStream(tempFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        val mimeType = context.contentResolver.getType(uri)
        val mediaType = mimeType?.toMediaTypeOrNull()

        val requestBody = tempFile.readBytes().toRequestBody(mediaType)

        return MultipartBody.Part.createFormData("file", tempFile.name, requestBody)
    }

    fun getFileName(context: Context, uri: Uri): String? {
        return "profile_image.jpg"
    }

    fun changePassword(dto: ChangePasswordDto) {
        viewModelScope.launch {
            try {
                apiService.changePassword(dto)

            } catch (e: Exception) {
                Log.e("Password", "Greška pri promeni šifre: ${e.message}")
            }
        }
    }
}