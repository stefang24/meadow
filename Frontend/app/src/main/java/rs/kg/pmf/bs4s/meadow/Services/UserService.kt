package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import rs.kg.pmf.bs4s.meadow.models.User
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse
import rs.kg.pmf.bs4s.meadow.models.VerifyRequestDto
import retrofit2.Call
import rs.kg.pmf.bs4s.meadow.models.TokenResponse
import rs.kg.pmf.bs4s.meadow.models.LoginRequestDto
import rs.kg.pmf.bs4s.meadow.models.UserResponseDto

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
    ): TokenResponse
    @POST("api/user/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<UserResponseDto>
}