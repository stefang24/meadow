package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.*
import rs.kg.pmf.bs4s.meadow.models.*

interface SecurityApiService {

    // ================================================
    // BLOCKING ENDPOINTS
    // ================================================

    @POST("api/blocking/block")
    suspend fun blockUser(
        @Body request: BlockUserRequest
    ): Response<Map<String, Any>>

    @POST("api/blocking/unblock")
    suspend fun unblockUser(
        @Body request: Map<String, Long>
    ): Response<Map<String, String>>

    @GET("api/blocking/blocked-users")
    suspend fun getBlockedUsers(): Response<BlockedUsersResponse>

    @GET("api/blocking/is-blocked/{targetUserId}")
    suspend fun isBlocked(
        @Path("targetUserId") targetUserId: Long
    ): Response<Map<String, Boolean>>

    // ================================================
    // REPORTING ENDPOINTS
    // ================================================

    @POST("api/reporting/report")
    suspend fun reportUser(
        @Body request: ReportUserRequest
    ): Response<Map<String, Any>>

    @GET("api/reporting/my-reports")
    suspend fun getMyReports(): Response<MyReportsResponse>

    @GET("api/reporting/my-ban-info")
    suspend fun getMyBanInfo(): Response<MyBanInfoResponse>

    // ================================================
    // ADMIN ENDPOINTS
    // ================================================

    @GET("api/admin/reports")
    suspend fun getAdminReports(
        @Query("status") status: String? = null
    ): Response<AdminReportsResponse>

    @GET("api/admin/reports/user/{userId}")
    suspend fun getAdminUserReports(
        @Path("userId") userId: Long
    ): Response<Map<String, Any>>

    @PUT("api/admin/reports/{reportId}")
    suspend fun updateReport(
        @Path("reportId") reportId: Long,
        @Body request: UpdateReportRequest
    ): Response<Map<String, String>>

    @GET("api/admin/banned-users")
    suspend fun getAdminBannedUsers(): Response<AdminBannedUsersResponse>

    @POST("api/admin/ban")
    suspend fun manualBanUser(
        @Body request: ManualBanRequest
    ): Response<Map<String, Any>>

    @GET("api/admin/unban-requests")
    suspend fun getAdminUnbanRequests(
        @Query("status") status: String? = null
    ): Response<AdminUnbanRequestsResponse>

    @PUT("api/admin/unban-requests/{requestId}")
    suspend fun reviewUnbanRequest(
        @Path("requestId") requestId: Long,
        @Body request: ReviewUnbanRequestRequest
    ): Response<Map<String, Any>>

    @POST("api/reporting/request-unban")
    suspend fun requestUnban(
        @Body request: Map<String, String>
    ): Response<Map<String, Any>>

    @GET("api/admin/stats")
    suspend fun getAdminStats(): Response<AdminStats>
}