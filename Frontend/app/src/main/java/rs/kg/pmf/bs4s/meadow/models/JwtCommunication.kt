package rs.kg.pmf.bs4s.meadow.models

data class RefreshJwtRequestDto(
    val refreshToken: String
)

data class RefreshJwtResponseDto(
    val jwtToken: String,
    val refreshToken: String
)