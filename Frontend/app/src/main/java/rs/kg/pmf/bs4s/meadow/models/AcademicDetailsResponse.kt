package rs.kg.pmf.bs4s.meadow.models

data class AcademicDetailsResponse(
    val message: String,
    val profileImageUrl: String?,
    val jwtToken: String,
    val refreshToken: String
)