package rs.kg.pmf.bs4s.meadow.Services

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import rs.kg.pmf.bs4s.meadow.models.AcademicDetailsResponse
import rs.kg.pmf.bs4s.meadow.models.User
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse
import rs.kg.pmf.bs4s.meadow.models.VerifyRequestDto
import rs.kg.pmf.bs4s.meadow.models.TokenResponseDto
import rs.kg.pmf.bs4s.meadow.models.LoginRequestDto
import rs.kg.pmf.bs4s.meadow.models.LoginResponse
import rs.kg.pmf.bs4s.meadow.models.NearbyUsersResponse
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtRequestDto
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtResponseDto
import rs.kg.pmf.bs4s.meadow.models.UserResponseDto
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.ForgotPasswordRequestDto
import rs.kg.pmf.bs4s.meadow.models.ResetPasswordRequestDto
import rs.kg.pmf.bs4s.meadow.userService

interface UserService {
    @GET("api/user/{userId}")
    suspend fun getUserById(
        @Path("userId") userId: Int
    ): User

    @POST("api/user/insertuser")
    suspend fun insertUser(@Body user: UserRegistration): UserRegistrationResponse

    @POST("api/user/exchange-verification-token")
    suspend fun exchangeVerificationToken(
        @Body request: VerifyRequestDto
    ): TokenResponseDto

    @POST("api/user/refreshjwt")
    suspend fun refreshJwtToken(
        @Body request: RefreshJwtRequestDto
    ): Response<RefreshJwtResponseDto>

    @POST("api/user/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<LoginResponseDto>

    @GET("api/user/test")
    suspend fun testJwt(): retrofit2.Response<Unit>

    @Multipart
    @POST("api/user/academic-details")
    suspend fun submitAcademicDetails(
        @Part("firstName") firstName: RequestBody,
        @Part("lastName") lastName: RequestBody,
        @Part("city") city: RequestBody,
        @Part("gender") gender: RequestBody,
        @Part("studyLevel") studyLevel: RequestBody,
        @Part("universityId") universityId: RequestBody,
        @Part("facultyId") facultyId: RequestBody,
        @Part("programId") programId: RequestBody,
        @Part image: MultipartBody.Part?
    ): Response<AcademicDetailsResponse>
    @POST("api/user/forgot-password")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequestDto
    ): Response<Unit>

    @POST("api/user/reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequestDto): retrofit2.Response<Unit>


    @GET("api/user/nearby")
    suspend fun getNearbyUsers(
        @Query("cities") cities: List<String>? = null,
        @Query("genders") genders: List<String>? = null,
        @Query("studyLevels") studyLevels: List<String>? = null,
        @Query("universityIds") universityIds: List<Long>? = null,
        @Query("facultyIds") facultyIds: List<Long>? = null,
        @Query("interestIds") interestIds: List<Long>? = null,
        @Query("maxDistanceInMeters") maxDistanceInMeters: Double? = null
    ): Response<NearbyUsersResponse>
}
