import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import rs.kg.pmf.bs4s.meadow.models.ChangePasswordDto
import rs.kg.pmf.bs4s.meadow.models.ChangePasswordResponse
import rs.kg.pmf.bs4s.meadow.models.Faculty
import rs.kg.pmf.bs4s.meadow.models.FacultyStudyProgram
import rs.kg.pmf.bs4s.meadow.models.Interest
import rs.kg.pmf.bs4s.meadow.models.InterestDto
import rs.kg.pmf.bs4s.meadow.models.StudyProgram
import rs.kg.pmf.bs4s.meadow.models.University
import rs.kg.pmf.bs4s.meadow.models.UpdateInterestDto
import rs.kg.pmf.bs4s.meadow.models.UserProfileDto
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse
import rs.kg.pmf.bs4s.meadow.models.LoginRequestDto
import rs.kg.pmf.bs4s.meadow.models.LoginResponseDto
import retrofit2.Response


interface ApiService {
    @GET("api/user/{userId}")
    suspend fun getUserById(
        @Path("userId") userId: Long
    ): UserProfileDto

    @POST("api/user/update-profile")
    suspend fun updateProfile(@Body user: UserProfileDto): String

    @GET("api/university/")
    suspend fun getAllUniversities(
    ): List<University>

    @GET("api/faculty/")
    suspend fun getAllFaculties(
    ): List<Faculty>

    @GET("api/program/")
    suspend fun getAllStudyPrograms(
    ): List<StudyProgram>

    @GET("api/faculty/study-programs")
    suspend fun getAllFacultyStudyPrograms(
    ): List<FacultyStudyProgram>

    @Multipart
    @POST("api/user/upload-image/{userId}")
    suspend fun uploadProfileImage(
        @Path("userId") userId: Long,
        @Part file: MultipartBody.Part
    ): ResponseBody

    @PUT(value = "api/user/change-password")
    suspend fun changePassword(
        @Body dto: ChangePasswordDto
    ): Response<ChangePasswordResponse>

    // Original endpoint - returns Interest entities
    @GET("api/user/all-interests")
    suspend fun getAllInterests(): List<Interest>

    // New endpoint for meetings - returns InterestDto with iconUrl
    // This is the same endpoint, but with different response type mapping
    @GET("api/user/all-interests")
    suspend fun getAllInterestsDto(): List<InterestDto>

    @PUT(value = "api/user/update-interests")
    suspend fun updateInterests(
        @Body dto: UpdateInterestDto
    ): String

    @POST("api/user/insertuser")
    suspend fun insertUser(@Body user: UserRegistration): UserRegistrationResponse
}