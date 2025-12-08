package rs.kg.pmf.bs4s.meadow.models

data class ChangePasswordDto(
    val userId: Long,
    val currentPassword: String,
    val newPassword: String
)