package rs.kg.pmf.bs4s.meadow.models

data class UserInterest(
    val userId: Long,
    val interestId: Long,

    val user: User? = null,
    val interest: Interest? = null
)