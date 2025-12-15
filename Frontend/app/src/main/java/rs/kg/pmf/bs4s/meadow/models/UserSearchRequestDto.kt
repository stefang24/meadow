package rs.kg.pmf.bs4s.meadow.models

data class UserSearchRequestDto(
    val cities: List<String>? = null,
    val genders: List<String>? = null,
    val studyLevels: List<String>? = null,

    val universityIds: List<Long>? = null,
    val facultyIds: List<Long>? = null,
    val interestNames: List<String>? = null,
    val activityTypes: List<String>? = null,

    val pageNumber: Int = 1,
    val pageSize: Int = 20
)