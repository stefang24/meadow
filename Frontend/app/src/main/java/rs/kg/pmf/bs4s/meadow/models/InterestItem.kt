import androidx.compose.ui.graphics.vector.ImageVector

enum class InterestType { Akademski, Aktivnost, Stil }

data class InterestItem(
    val id: Long,
    val label: String,
    val icon: ImageVector,
    val type: InterestType,
    val isSelected: Boolean = false,
    val iconUrl: String? = null  // ✅ ADDED
)