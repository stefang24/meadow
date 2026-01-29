package rs.kg.pmf.bs4s.meadow.models

data class User(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val verified: Boolean = false,
    val picture: String,
    val city: String,
    val studyLevel: String,
    val gender: String,
    val facultyStudyProgramId: Long,
    val facultyStudyProgram: FacultyStudyProgram,
    val userInterests: List<UserInterest> = listOf()
)