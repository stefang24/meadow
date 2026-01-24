import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary

@Composable
fun BottomBar(navController: NavController) {
    val context = LocalContext.current
    val prefsManager = remember { SharedPreferencesManager(context) }
    val currentUserId = prefsManager.getUserId()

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
        val currentRoute = navBackStackEntry?.destination?.route
        val currentDestination = navBackStackEntry?.destination

        navItems.forEach { item ->
            // ⭐ Simple selection logic based on current route
            val isSelected = when (item) {
                BottomNavItem.Home -> {
                    currentRoute == Routes.HomeTab ||
                            currentRoute == Routes.Map
                }
                BottomNavItem.Search -> {
                    currentRoute == Routes.Search
                }
                BottomNavItem.Invitations -> {
                    currentRoute == Routes.InvitationsTab
                }
                BottomNavItem.Events -> {
                    currentRoute == Routes.EventsTab
                }
                BottomNavItem.Profile -> {
                    // Selected if viewing own profile, interests, chats, admin, or blocked users
//                    currentRoute == Routes.profile(currentUserId) ||
//                            currentRoute?.startsWith("${Routes.ProfileBase}/") == true &&
//                            currentRoute == Routes.profile(currentUserId) ||
//                            currentRoute == Routes.Interests ||
//                            currentRoute == Routes.ChatList ||
//                            currentRoute?.startsWith("chat/") == true ||
//                            currentRoute == Routes.BlockedUsers ||
//                            currentRoute == Routes.AdminDashboard ||
//                            currentRoute == Routes.AdminReports ||
//                            currentRoute == Routes.AdminUnbanRequests ||
//                            currentRoute == Routes.AdminBannedUsers
                   currentRoute == Routes.ProfileBase
                }
            }

            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                selected = currentDestination?.hierarchy?.any { it.route == item.route || (item.route == "ProfileScreen" && (it.route == "InterestSelectionScreen" || it.route?.contains("ProfileScreen") ?: false))} == true,
                onClick = {
                    val targetRoute = if (item == BottomNavItem.Profile) {
                        Routes.profile(currentUserId)
                    } else {
                        item.route
                    }

                    // 2. Always navigate logic
                    navController.navigate(targetRoute) {
                        // Pop up to the start destination of the graph to avoid stacking screens
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = false // Set to false to always refresh the screen
                        }
                        // Avoid multiple copies of the same destination when re-selecting the same item
                        launchSingleTop = true
                        // Restore state only if you want to keep scroll positions, etc.
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PurplePrimary,
                    selectedTextColor = PurplePrimary,
                    indicatorColor = Color.Transparent // Cleaner look
                )
            )
        }
    }
}