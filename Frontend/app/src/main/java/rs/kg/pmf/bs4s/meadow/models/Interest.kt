package rs.kg.pmf.bs4s.meadow.models

data class Interest(
    val id: Long,
    val name: String,
    val category: String,
    val userInterests: List<UserInterest> = emptyList()
)