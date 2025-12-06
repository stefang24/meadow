import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import rs.kg.pmf.bs4s.meadow.config.Routes

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem(Routes.Home, Icons.Default.Home, "Početna")
    object Search : BottomNavItem("Destinations.SEARCH_ROUTE", Icons.Default.Search, "Pretraga")
    object Invitations : BottomNavItem("Destinations.INVITATIONS_ROUTE", Icons.Default.Notifications, "Pozivnice")
    object Events : BottomNavItem("Destinations.EVENTS_ROUTE", Icons.Default.DateRange, "Događaji")
    object Profile : BottomNavItem(Routes.Profil, Icons.Default.Person, "Profil")
}