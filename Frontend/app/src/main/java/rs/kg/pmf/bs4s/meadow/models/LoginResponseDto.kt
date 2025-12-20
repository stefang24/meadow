package rs.kg.pmf.bs4s.meadow.models

data class LoginResponseDto(
    val message: String,
    val jwtToken: String?,
    val refreshToken: String?
)
