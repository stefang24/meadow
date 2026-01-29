package rs.kg.pmf.bs4s.meadow.models

data class Faculty(
    val id: Long,
    val name: String,
    val city: String,
    val universityId: Long,
    val university: University?,

    val facultyStudyPrograms: List<FacultyStudyProgram>? = emptyList()
)