package rs.kg.pmf.bs4s.meadow.models

data class UserSearchResponseDto(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val picture: String,
    val city: String,
    val gender: String,
    val studyLevel: String,

    val studyProgramName: String,
    val facultyName: String,
    val universityName: String,

    val interests: List<InterestLookupDto>
)