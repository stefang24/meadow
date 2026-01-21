package rs.kg.pmf.bs4s.meadow.models

data class ErrorResponse(
    val message: String,
    val hint: String? = null,
    val action: String? = null
)