package rs.kg.pmf.bs4s.meadow.Services
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import rs.kg.pmf.bs4s.meadow.models.User
import rs.kg.pmf.bs4s.meadow.models.UserRegistration
import rs.kg.pmf.bs4s.meadow.models.UserRegistrationResponse

interface UserService {
    @GET("api/user/{userId}")
    suspend fun getUserById(
        @Path("userId") userId: Int
    ): User

    @POST("api/user/insertuser")
    suspend fun insertUser(@Body user: UserRegistration): UserRegistrationResponse
}