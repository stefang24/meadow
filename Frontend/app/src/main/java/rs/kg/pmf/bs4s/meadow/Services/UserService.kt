import retrofit2.http.GET
import retrofit2.http.Path
import rs.kg.pmf.bs4s.meadow.models.User

interface UserService {
    @GET("api/user/{userId}")
    suspend fun getUserById(
        @Path("userId") userId: Int
    ): User
}