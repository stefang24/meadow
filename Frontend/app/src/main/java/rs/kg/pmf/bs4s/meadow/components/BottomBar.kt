import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary

@Composable
fun BottomBar(navController: NavController) {
    val context = LocalContext.current
    val prefsManager = remember { SharedPreferencesManager(context) }

    val navItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Search,
        BottomNavItem.Invitations,
        BottomNavItem.Events,
        BottomNavItem.Profile
    )

    NavigationBar(
        containerColor = Color.White,
        contentColor = Black
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        navItems.forEach { item ->
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                selected = currentDestination?.hierarchy?.any { it.route == item.route || (item.route == "ProfileScreen" && (it.route == "InterestSelectionScreen" || it.route?.contains("ProfileScreen") ?: false))} == true,
                onClick = {
                    if (item == BottomNavItem.Profile) {
                        val currentUserId = prefsManager.getUserId()
                        navController.navigate("${Routes.Profil}/$currentUserId") {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PurplePrimary,
                    selectedTextColor = PurplePrimary,
                    indicatorColor = MaterialTheme.colorScheme.background
                )
            )
        }
    }
}