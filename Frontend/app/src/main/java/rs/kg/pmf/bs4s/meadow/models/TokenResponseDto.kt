package rs.kg.pmf.bs4s.meadow.models

data class TokenResponseDto(
    val success: Boolean,
    val message: String,
    val jwtToken: String?,
    val refreshToken: String?
)
