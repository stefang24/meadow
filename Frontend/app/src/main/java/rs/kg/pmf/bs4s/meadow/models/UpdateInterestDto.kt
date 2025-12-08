package rs.kg.pmf.bs4s.meadow.models

data class UpdateInterestDto (
    val userId: Long,
    val interests: List<Long>
)