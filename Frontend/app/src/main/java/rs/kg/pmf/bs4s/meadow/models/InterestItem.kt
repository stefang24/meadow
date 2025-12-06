import androidx.compose.ui.graphics.vector.ImageVector

enum class InterestType { ACADEMIC, ACTIVITY, STYLE }

data class InterestItem(
    val id: Int,
    val label: String,
    val icon: ImageVector,
    val type: InterestType,
    val isSelected: Boolean = false
)