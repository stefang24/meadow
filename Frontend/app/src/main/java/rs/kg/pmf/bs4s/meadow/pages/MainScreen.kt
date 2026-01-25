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
import rs.kg.pmf.bs4s.meadow.Views.HomeViewModelFactory
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.HomeScreen
import rs.kg.pmf.bs4s.meadow.pages.BlockedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.MapScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminBannedUsersScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminDashboardScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminReportsScreen
import rs.kg.pmf.bs4s.meadow.pages.admin.AdminUnbanRequestsScreen
import rs.kg.pmf.bs4s.meadow.Views.InvitationsViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.InvitationsScreen

const val TAG = "NavigationDebug"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    searchViewModelFactory: SearchViewModelFactory,
    meetingsViewModelFactory: MeetingsListViewModelFactory,
    homeViewModelFactory: HomeViewModelFactory,
    logOutNav: NavController
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefsManager = remember { SharedPreferencesManager(context) }
    val meetingsApi = RetrofitClient.meetingsApi
    val meetingListViewModel: MeetingsListViewModel = viewModel(factory = meetingsViewModelFactory)
    val apiService : ApiService = RetrofitClient.apiService
    val meetings by meetingListViewModel.uiState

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
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            // ⭐ ALWAYS SHOW BOTTOM BAR
            if (currentRoute?.startsWith("chat/") != true && currentRoute?.startsWith("create_meeting") != true) {
                BottomBar(navController = navController)
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Routes.HomeTab,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Routes.HomeTab) {
                HomeScreen(
                    navController = navController,
                    factory = homeViewModelFactory
                )
            }

            composable(Routes.Search) {
                SearchScreen(
                    navController = navController,
                    factory = searchViewModelFactory
                )
            }

            composable(Routes.EventsTab) {
                MeetingsListScreen(
                    viewModelFactory = meetingsViewModelFactory,
                    onCreateMeetingClick = {
                        navController.navigate("create_meeting")
                    },
                    onMeetingClick = { meetingId ->
                        navController.navigate("meeting_details/$meetingId")
                    }
                )
            }

            composable(Routes.InvitationsTab) {
                InvitationsScreen(
                    viewModelFactory = InvitationsViewModelFactory(meetingsApi),
                    onMeetingClick = { meetingId ->
                        navController.navigate("meeting_details/$meetingId")
                    }
                )
            }

            composable(Routes.Interests) {
                InterestSelectionScreen(
                    prefsManager.getUserId(),
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "${Routes.ProfileBase}/{userId}",
                arguments = listOf(navArgument("userId") { type = NavType.LongType })
            ) { backStackEntry ->
                val userId = backStackEntry.arguments?.getLong("userId")
                    ?: prefsManager.getUserId()

                ProfileScreen(
                    navController,
                    userId,
                    onInterestsClick = {
                        navController.navigate(Routes.Interests)
                    },
                    onChatClick = {
                        navController.navigate(Routes.ChatList)
                    },
                    logOutNav = logOutNav
                )
            }

            composable(Routes.ChatList) {
                ChatListScreen(
                    navController = navController,
                    chatManager = chatManager
                )
            }

            // ✅ FIXED: Create Meeting with proper factory
            composable("create_meeting") {
                CreateMeetingScreen(
                    viewModelFactory = CreateMeetingViewModelFactory(
                        meetingsApi = meetingsApi,
                        apiService = apiService
                    ),
                    onSuccess = {
                        navController.popBackStack()
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // ✅ FIXED: Meeting Details with onChatClick
            composable(
                route = "meeting_details/{meetingId}",
                arguments = listOf(
                    navArgument("meetingId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val meetingId = backStackEntry.arguments?.getLong("meetingId") ?: 0L

                MeetingDetailsScreen(
                    viewModelFactory = MeetingDetailsViewModelFactory(
                        meetingsApi = meetingsApi,
                        meetingId = meetingId
                    ),
                    onBackClick = { navController.popBackStack() },
                    onEditClick = {
                        navController.navigate("edit_meeting/$meetingId")
                    },
                    onChatClick = { chatId ->
                        // Navigate to group chat for the meeting
                        navController.navigate(
                            "chat/$chatId?chatName=Meeting Chat&chatType=Group&recipientUserId=0&chatImage="
                        )
                    }
                )
            }

            // ✅ FIXED: Edit Meeting with proper factory
            composable(
                route = "edit_meeting/{meetingId}",
                arguments = listOf(
                    navArgument("meetingId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val meetingId = backStackEntry.arguments?.getLong("meetingId") ?: 0L

                EditMeetingScreen(
                    viewModelFactory = EditMeetingViewModelFactory(
                        meetingsApi = meetingsApi,
                        apiService = apiService,
                        meetingId = meetingId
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