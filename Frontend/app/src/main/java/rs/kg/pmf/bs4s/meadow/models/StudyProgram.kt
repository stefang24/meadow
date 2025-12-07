package rs.kg.pmf.bs4s.meadow.models

data class StudyProgram(
    val id: Long,
    val name: String,
    val facultyStudyPrograms: List<FacultyStudyProgram>? = emptyList(),
)