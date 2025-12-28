package rs.kg.pmf.bs4s.meadow.models

data class ResetPasswordRequestDto(
    val token: String,
    val newPassword: String
)