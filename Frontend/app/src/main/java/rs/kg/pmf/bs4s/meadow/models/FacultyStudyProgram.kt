package rs.kg.pmf.bs4s.meadow.models

data class FacultyStudyProgram(
    val id: Long,
    val facultyId: Long,
    val studyProgramId: Long,
    val faculty: Faculty?,
    val studyProgram: StudyProgram?,
    val enrolledUsers: List<User> = listOf()
)