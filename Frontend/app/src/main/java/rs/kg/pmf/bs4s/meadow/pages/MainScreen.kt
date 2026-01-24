import android.os.Build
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.manager.ChatManager
import rs.kg.pmf.bs4s.meadow.pages.ChatListScreen
import rs.kg.pmf.bs4s.meadow.pages.ChatScreen
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.BASE_URL
import rs.kg.pmf.bs4s.meadow.Views.CreateMeetingViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModel
import rs.kg.pmf.bs4s.meadow.Views.LoginViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.MeetingDetailsViewModelFactory
import rs.kg.pmf.bs4s.meadow.lookupApi
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.pages.CreateMeetingScreen
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.MeetingDetailsScreen
import rs.kg.pmf.bs4s.meadow.pages.MeetingsListScreen
import rs.kg.pmf.bs4s.meadow.Views.EditMeetingViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.EditMeetingScreen
import rs.kg.pmf.bs4s.meadow.Views.MeetingsViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingsViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.HomeScreen
import rs.kg.pmf.bs4s.meadow.pages.BlockedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.pages.MapScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminBannedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminDashboardScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminReportsScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminUnbanRequestsScreen

const val TAG = "NavigationDebug"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(searchViewModelFactory: SearchViewModelFactory,  meetingsViewModelFactory: MeetingsViewModelFactory,homeViewModelFactory: HomeViewModelFactory, logOutNav : NavController ) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val prefsManager = remember { SharedPreferencesManager(context) }
    val meetingsApi = RetrofitClient.meetingsApi
    val meetingsViewModel: MeetingsViewModel = viewModel(factory = meetingsViewModelFactory)
    val meetings by meetingsViewModel.meetings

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

        val isBanned = prefsManager.getBan()
        if (isBanned == "yes") {
            chatManager.disconnect()
            prefsManager.clearAll()
            logOutNav.navigate(Routes.Login) {
                popUpTo(0) { inclusive = true }
            }
        }

        onDispose {
            chatManager.disconnect()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val currentRoute = currentDestination?.route
    if (currentRoute != null) {
        Log.d(TAG, "Trenutna ruta: $currentRoute")
    }



    Scaffold(
        bottomBar = {
            BottomBar(navController = navController)
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Routes.Home,
            modifier = Modifier.padding(paddingValues)
        ) {
            //composable(Routes.Home) { HomeScreen() }
            composable(Routes.Home) {
                HomeScreen(
                    navController = navController,
                    factory = homeViewModelFactory  // PASS THE FACTORY
                )
            }
            composable(Routes.Search) {
                SearchScreen(
                    navController = navController,
                    factory = searchViewModelFactory
                )
            }
            composable("Destinations.INVITATIONS_ROUTE") { Text("Pozivnice Screen") }
            composable("Destinations.EVENTS_ROUTE") {
                MeetingsListScreen(
                    meetings = meetings, // <--- SADA PROSLEĐUJEŠ LISTU KOJA JE NEDOSTAJALA
                    onCreateMeetingClick = {
                        navController.navigate("create_meeting")
                    },
                    onMeetingClick = { meetingId ->
                        navController.navigate("meeting_details/$meetingId")
                    }
                )
            }


            composable(Routes.Interests) {
                InterestSelectionScreen(prefsManager.getUserId() ,onBack = { navController.popBackStack() })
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
                    navController = navController,
                    chatManager = chatManager
                )
            }
            composable("create_meeting") {
                CreateMeetingScreen(
                    viewModel = viewModel(
                        factory = CreateMeetingViewModelFactory(
                            meetingsApi = meetingsApi,
                            lookupApi = lookupApi
                        )
                    ),
                    onSuccess = {
                        navController.popBackStack()
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
            composable(
                route = "meeting_details/{meetingId}",
                arguments = listOf(
                    navArgument("meetingId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val meetingId = backStackEntry.arguments?.getLong("meetingId") ?: 0L

                MeetingDetailsScreen(
                    viewModel = viewModel(
                        factory = MeetingDetailsViewModelFactory(
                            meetingsApi = meetingsApi,
                            lookupApi = lookupApi,
                            meetingId = meetingId
                        )
                    ),
                    onBackClick = { navController.popBackStack() },
                    onEditClick = {
                        navController.navigate("edit_meeting/$meetingId")
                    }
                )
            }
            composable(
                route = "edit_meeting/{meetingId}",
                arguments = listOf(
                    navArgument("meetingId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val meetingId = backStackEntry.arguments?.getLong("meetingId") ?: 0L

                EditMeetingScreen(
                    viewModel = viewModel(
                        factory = EditMeetingViewModelFactory(
                            meetingsApi = meetingsApi,
                            lookupApi = lookupApi,
                            meetingId = meetingId
                        )
                    ),
                    onSuccess = {
                        navController.popBackStack()
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.Map) {
                MapScreen(navController)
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
                    navController = navController,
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
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize(),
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
    }
}
