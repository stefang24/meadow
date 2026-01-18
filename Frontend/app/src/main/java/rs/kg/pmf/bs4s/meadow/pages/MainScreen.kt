import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.Routes
import rs.kg.pmf.bs4s.meadow.models.UserProfile
import rs.kg.pmf.bs4s.meadow.pages.ProfileScreen
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.SearchScreen
import android.provider.Settings
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import rs.kg.pmf.bs4s.meadow.manager.ChatManager
import rs.kg.pmf.bs4s.meadow.pages.ChatListScreen
import rs.kg.pmf.bs4s.meadow.pages.ChatScreen
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.BASE_URL
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.BlockedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminBannedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminDashboardScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminReportsScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminUnbanRequestsScreen
import rs.kg.pmf.bs4s.meadow.pages.MapScreen

const val TAG = "NavigationDebug"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(searchViewModelFactory: SearchViewModelFactory, logOutNav : NavController) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val prefsManager = remember { SharedPreferencesManager(context) }

    val chatManager = remember {
        ChatManager(BASE_URL) {
            prefsManager.getJwtToken() ?: ""
        }
    }

    LaunchedEffect(chatManager) {
        val deviceId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )

        chatManager.connect(
            deviceType = "Android",
            deviceId = deviceId
        ) {
            Log.d("Chat", "Connected to SignalR from MainScreen")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            chatManager.disconnect()
        }
    }

    val navBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val currentRoute = currentDestination?.route
    if (currentRoute != null) {
        Log.d(TAG, "Trenutna ruta: $currentRoute")
    }

    Scaffold(
        bottomBar = {
            BottomBar(navController = innerNavController)
        }
    ) { paddingValues ->
        NavHost(
            navController = innerNavController,
            startDestination = Routes.Home,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Routes.Home) {
                HomeScreen(mainNavController = mainNavController)
            }

            composable(Routes.Search) {
                SearchScreen(
                    navController = innerNavController,
                    factory = searchViewModelFactory
                )
            }

            composable("Destinations.INVITATIONS_ROUTE") {
                Text("Pozivnice Screen")
            }

            composable("Destinations.EVENTS_ROUTE") {
                Text("Događaji Screen")
            }

            composable(Routes.Interests) {
                InterestSelectionScreen(
                    prefsManager.getUserId(),
                    onBack = { innerNavController.popBackStack() }
                )
            }
            composable(
                route = Routes.Profil + "/{userId}",
                arguments = listOf(navArgument("userId") { type = NavType.LongType })
            ) { backStackEntry ->
                val userId = backStackEntry.arguments?.getLong("userId") ?: prefsManager.getUserId()
                ProfileScreen(navController,
                    userId
                    , onInterestsClick = {
                    navController.navigate(Routes.Interests)
                }, onChatClick = {
                    navController.navigate(Routes.ChatList)
                },
                    logOutNav = logOutNav)
            }

            composable(Routes.ChatList) {
                ChatListScreen(
                    navController = innerNavController,
                    chatManager = chatManager
                )
            }

            composable(Routes.BlockedUsers) {
                BlockedUsersScreen(navController)
            }

            composable(Routes.AdminDashboard) {
                AdminDashboardScreen(navController)
            }

            composable(Routes.AdminReports) {
                AdminReportsScreen(navController)
            }

            composable(Routes.AdminUnbanRequests) {
                AdminUnbanRequestsScreen(navController)
            }

            composable(Routes.AdminBannedUsers) {
                AdminBannedUsersScreen(navController)
            }

            composable(
                route = "chat/{chatId}?chatName={chatName}&chatType={chatType}&recipientUserId={recipientUserId}&chatImage={chatImage}",
                arguments = listOf(
                    navArgument("chatId") { type = NavType.LongType },
                    navArgument("chatName") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("chatType") {
                        type = NavType.StringType
                        defaultValue = "Private"
                    },
                    navArgument("recipientUserId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("chatImage") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getLong("chatId") ?: 0L
                val chatName = backStackEntry.arguments?.getString("chatName") ?: ""
                val chatType = backStackEntry.arguments?.getString("chatType") ?: "Private"
                val recipientUserId = backStackEntry.arguments?.getLong("recipientUserId") ?: 0L
                val chatImage = backStackEntry.arguments?.getString("chatImage") ?: ""
                val currentUserId = prefsManager.getUserId()

                ChatScreen(
                    navController = innerNavController,
                    chatId = chatId,
                    chatName = chatName,
                    chatType = chatType,
                    recipientUserId = recipientUserId,
                    chatManager = chatManager,
                    currentUserId = currentUserId,
                    chatImage = chatImage
                )
            }
        }
    }
}

@Composable
fun HomeScreen(mainNavController: NavController) {  // ✅ Samo main nav
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.meadow_logo),
            contentDescription = "Meadow Logo",
            modifier = Modifier
                .width(150.dp)
                .height(150.dp)
                .align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dobrodošli na home")

        Button(onClick = {
            Log.d(TAG, "🗺️ Navigating to Map...")
            mainNavController.navigate(Routes.Map)  // ✅ Use MAIN nav controller
        }) {
            Text("idi na mapu")
        }
    }
}