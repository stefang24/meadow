package rs.kg.pmf.bs4s.meadow.config

object Routes {
    // Outer NavHost routes (MainActivity.kt)
    const val Registration = "RegistrationScreen"
    const val Login = "Login"
    const val Home = "MainScreen"  // Points to MainScreen with bottom nav
    const val Verification = "Verification"
    const val AcademicDetails = "AcademicDetails"
    const val BannedScreen = "banned_screen"

    fun chat(
        chatId: Long,
        chatName: String = "",
        chatType: String = "Private",
        recipientUserId: Long = 1
    ): String {
        return "chat/$chatId?chatName=$chatName&chatType=$chatType&recipientUserId=$recipientUserId"
    }
    const val ForgotPassword = "forgot-password"
    const val ResetPassword = "reset-password"
    // Inner NavHost routes (MainScreen.kt) - Bottom Nav Tabs
    const val HomeTab = "HomeTab"
    const val Search = "SearchScreen"
    const val InvitationsTab = "Destinations.INVITATIONS_ROUTE"
    const val EventsTab = "Destinations.EVENTS_ROUTE"

    // Non-tab routes in inner NavHost
    const val Interests = "InterestSelectionScreen"
    const val Map = "MapScreen"
    const val ChatList = "chat_list"
    const val BlockedUsers = "blocked_users"

    // Profile routes
    const val ProfileBase = "ProfileScreen"
    fun profile(userId: Long) = "$ProfileBase/$userId"

    // Admin routes
    const val AdminDashboard = "admin_dashboard"
    const val AdminReports = "admin_reports"
    const val AdminBannedUsers = "admin_banned_users"
    const val AdminUnbanRequests = "admin_unban_requests"

    // Chat route helper
    fun chat(
        chatId: Long,
        chatName: String = "",
        chatType: String = "Private",
        recipientUserId: Long = 1,
        chatImage: String = ""
    ): String {
        return "chat/$chatId?chatName=$chatName&chatType=$chatType&recipientUserId=$recipientUserId&chatImage=$chatImage"
    }
}