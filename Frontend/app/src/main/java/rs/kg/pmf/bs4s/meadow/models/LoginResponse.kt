package rs.kg.pmf.bs4s.meadow.models

data class LoginResponse (
    val jwt: String,
    val id: Long,
    val role: String,
    val isBanned: Boolean,
    val refreshToken: String,
    val profileCompleted: Boolean 
)