package rs.kg.pmf.bs4s.meadow.models

data class University(
    val id: Long,
    val name: String,
    val city: String,

    val faculties: List<Faculty> = emptyList()
)