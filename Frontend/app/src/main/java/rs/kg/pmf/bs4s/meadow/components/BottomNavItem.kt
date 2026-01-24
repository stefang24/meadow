import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import rs.kg.pmf.bs4s.meadow.config.Routes

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem(Routes.HomeTab, Icons.Default.Home, "Početna")
    object Search : BottomNavItem(Routes.Search, Icons.Default.Search, "Pretraga")
    object Invitations : BottomNavItem(Routes.InvitationsTab, Icons.Default.Notifications, "Pozivnice")
    object Events : BottomNavItem(Routes.EventsTab, Icons.Default.DateRange, "Događaji")
    object Profile : BottomNavItem(Routes.ProfileBase, Icons.Default.Person, "Profil")
}