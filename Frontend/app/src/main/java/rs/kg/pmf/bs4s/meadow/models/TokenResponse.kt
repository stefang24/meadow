package rs.kg.pmf.bs4s.meadow.models

data class TokenResponse(
    val jwtToken: String,
    val refreshToken: String
)