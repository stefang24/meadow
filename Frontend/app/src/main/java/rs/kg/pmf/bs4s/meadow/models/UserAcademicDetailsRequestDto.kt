package rs.kg.pmf.bs4s.meadow.models

data class UserAcademicDetailsRequestDto(
    val firstName: String,
    val lastName: String,
    val city: String,
    val gender: String,
    val studyLevel: String,
    val universityId: Long,
    val facultyId: Long,
    val programId: Long
)
