package rs.kg.pmf.bs4s.meadow.models

import com.google.gson.annotations.SerializedName

// ================================================
// BLOCKED USER
// ================================================
data class BlockedUser(
    @SerializedName("blockId") val blockId: Long,
    @SerializedName("userId") val userId: Long,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String,
    @SerializedName("picture") val picture: String?,
    @SerializedName("blockedAt") val blockedAt: String,
    @SerializedName("reason") val reason: String?
)

data class BlockedUsersResponse(
    @SerializedName("blockedUsers") val blockedUsers: List<BlockedUser>,
    @SerializedName("count") val count: Int
)

// ================================================
// USER REPORT
// ================================================
data class ReportUserRequest(
    @SerializedName("reportedUserId") val reportedUserId: Long,
    @SerializedName("reason") val reason: String, // Harassment, Spam, Inappropriate, Fake, Other
    @SerializedName("description") val description: String?
)

data class UserReport(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("reportedUser") val reportedUser: ReportedUserInfo,
    @SerializedName("reason") val reason: String,
    @SerializedName("description") val description: String?,
    @SerializedName("status") val status: String,
    @SerializedName("reportedAt") val reportedAt: String,
    @SerializedName("reviewedAt") val reviewedAt: String?,
    @SerializedName("adminNotes") val adminNotes: String?
)

data class ReportedUserInfo(
    @SerializedName("userId") val userId: Long,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String
)

data class MyReportsResponse(
    @SerializedName("reports") val reports: List<UserReport>,
    @SerializedName("count") val count: Int
)

// ================================================
// BAN INFO
// ================================================
data class BanInfo(
    @SerializedName("banId") val banId: Long,
    @SerializedName("reason") val reason: String,
    @SerializedName("banType") val banType: String,
    @SerializedName("bannedAt") val bannedAt: String,
    @SerializedName("expiresAt") val expiresAt: String?
)

data class BanReportInfo(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("reason") val reason: String,
    @SerializedName("description") val description: String?,
    @SerializedName("reportedAt") val reportedAt: String
)

data class UnbanRequestInfo(
    @SerializedName("requestId") val requestId: Long,
    @SerializedName("status") val status: String,
    @SerializedName("requestedAt") val requestedAt: String,
    @SerializedName("reviewedAt") val reviewedAt: String?,
    @SerializedName("adminResponse") val adminResponse: String?
)

data class MyBanInfoResponse(
    @SerializedName("isBanned") val isBanned: Boolean,
    @SerializedName("ban") val ban: BanInfo?,
    @SerializedName("reportCount") val reportCount: Int?,
    @SerializedName("reports") val reports: List<BanReportInfo>?,
    @SerializedName("unbanRequest") val unbanRequest: UnbanRequestInfo?,
    @SerializedName("canRequestUnban") val canRequestUnban: Boolean?
)

// ================================================
// UNBAN REQUEST
// ================================================
data class RequestUnbanRequest(
    @SerializedName("message") val message: String
)

// ================================================
// ADMIN MODELS
// ================================================

// Admin Report
data class AdminReport(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("reporter") val reporter: AdminUserInfo,
    @SerializedName("reportedUser") val reportedUser: AdminReportedUserInfo,
    @SerializedName("reason") val reason: String,
    @SerializedName("description") val description: String?,
    @SerializedName("status") val status: String,
    @SerializedName("reportedAt") val reportedAt: String,
    @SerializedName("reviewedBy") val reviewedBy: AdminUserInfo?,
    @SerializedName("reviewedAt") val reviewedAt: String?,
    @SerializedName("adminNotes") val adminNotes: String?
)

data class AdminUserInfo(
    @SerializedName("userId") val userId: Long,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String?
)

data class AdminReportedUserInfo(
    @SerializedName("userId") val userId: Long,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String,
    @SerializedName("reportCount") val reportCount: Int,
    @SerializedName("isBanned") val isBanned: Boolean
)

data class AdminReportsStats(
    @SerializedName("total") val total: Int,
    @SerializedName("pending") val pending: Int,
    @SerializedName("underReview") val underReview: Int,
    @SerializedName("resolved") val resolved: Int,
    @SerializedName("dismissed") val dismissed: Int
)

data class AdminReportsResponse(
    @SerializedName("reports") val reports: List<AdminReport>,
    @SerializedName("stats") val stats: AdminReportsStats
)

// Admin Banned User
data class AdminBannedUser(
    @SerializedName("banId") val banId: Long,
    @SerializedName("user") val user: AdminUserInfo,
    @SerializedName("banType") val banType: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("bannedAt") val bannedAt: String,
    @SerializedName("expiresAt") val expiresAt: String?,
    @SerializedName("bannedBy") val bannedBy: AdminUserInfo?
)

data class AdminBannedUsersResponse(
    @SerializedName("bannedUsers") val bannedUsers: List<AdminBannedUser>,
    @SerializedName("count") val count: Int
)

// Admin Unban Request
data class AdminUnbanRequest(
    @SerializedName("requestId") val requestId: Long,
    @SerializedName("user") val user: AdminUserInfo,
    @SerializedName("ban") val ban: AdminBanInfo,
    @SerializedName("requestMessage") val requestMessage: String,
    @SerializedName("requestedAt") val requestedAt: String,
    @SerializedName("status") val status: String,
    @SerializedName("reviewedBy") val reviewedBy: AdminUserInfo?,
    @SerializedName("reviewedAt") val reviewedAt: String?,
    @SerializedName("adminResponse") val adminResponse: String?
)

data class AdminBanInfo(
    @SerializedName("banId") val banId: Long,
    @SerializedName("banType") val banType: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("bannedAt") val bannedAt: String
)

data class AdminUnbanRequestsResponse(
    @SerializedName("requests") val requests: List<AdminUnbanRequest>,
    @SerializedName("count") val count: Int,
    @SerializedName("pending") val pending: Int
)

// Admin Stats
data class AdminStats(
    @SerializedName("users") val users: AdminUsersStats,
    @SerializedName("reports") val reports: AdminReportsStatsSimple,
    @SerializedName("bans") val bans: AdminBansStats,
    @SerializedName("unbanRequests") val unbanRequests: AdminUnbanRequestsStats,
    @SerializedName("topReportedUsers") val topReportedUsers: List<TopReportedUser>
)

data class AdminUsersStats(
    @SerializedName("total") val total: Int,
    @SerializedName("banned") val banned: Int
)

data class AdminReportsStatsSimple(
    @SerializedName("total") val total: Int,
    @SerializedName("pending") val pending: Int
)

data class AdminBansStats(
    @SerializedName("total") val total: Int,
    @SerializedName("autoBans") val autoBans: Int,
    @SerializedName("manualBans") val manualBans: Int
)

data class AdminUnbanRequestsStats(
    @SerializedName("pending") val pending: Int
)

data class TopReportedUser(
    @SerializedName("userId") val userId: Long,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("reportCount") val reportCount: Int,
    @SerializedName("isBanned") val isBanned: Boolean
)

// Update Report Request
data class UpdateReportRequest(
    @SerializedName("status") val status: String,
    @SerializedName("adminNotes") val adminNotes: String?
)

// Review Unban Request
data class ReviewUnbanRequestRequest(
    @SerializedName("approved") val approved: Boolean,
    @SerializedName("response") val response: String
)

// Manual Ban Request
data class ManualBanRequest(
    @SerializedName("userId") val userId: Long,
    @SerializedName("reason") val reason: String,
    @SerializedName("expiresAt") val expiresAt: String?
)

data class BlockUserRequest(
    @SerializedName("userIdToBlock") val userIdToBlock: Long,
    @SerializedName("reason") val reason: String?
)