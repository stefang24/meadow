package rs.kg.pmf.bs4s.meadow.models

data class LookupDto(
    val id: Long,
    val name: String
)

data class InterestLookupDto(
    val id: Long,
    val name: String,
    val category: String
)