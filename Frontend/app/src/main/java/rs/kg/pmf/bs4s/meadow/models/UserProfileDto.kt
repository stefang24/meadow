package rs.kg.pmf.bs4s.meadow.models

data class UserProfileDto(
    val id: Long,
    var firstName: String,
    var lastName: String,
    val email: String,
    val verified: Boolean,
    val picture: String,
    var city: String,
    var studyLevel: String,
    var gender: String,
    var programName: String,
    var facultyName: String,
    var universityName: String,
    val userInterests: List<Long>,
    var facultyStudyProgramId: Long,
    val role: String,
)