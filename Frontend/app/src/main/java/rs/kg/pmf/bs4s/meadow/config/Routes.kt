package rs.kg.pmf.bs4s.meadow.config

object Routes {
    var Registration="RegistrationScreen"
    var Login="Login"
    var Profil="ProfileScreen"
    var Home = "MainScreen"
    var Interests = "InterestSelectionScreen"
    var Verification="Verification"
    var Search = "SearchScreen"

    var AcademicDetails="AcademicDetails"

    var Map="MapScreen"
    var ChatList = "chat_list"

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

    const val BlockedUsers = "blocked_users"

    // Admin routes
    const val AdminDashboard = "admin_dashboard"
    const val AdminReports = "admin_reports"
    const val AdminBannedUsers = "admin_banned_users"
    const val AdminUnbanRequests = "admin_unban_requests"
    const val BannedScreen = "banned_screen"

}