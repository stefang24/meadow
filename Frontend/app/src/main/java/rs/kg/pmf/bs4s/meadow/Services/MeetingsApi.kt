package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.*
import rs.kg.pmf.bs4s.meadow.models.*

interface MeetingsApi {

    // ============================================================================
    // MEETING MANAGEMENT
    // ============================================================================

    /**
     * Create a new meeting
     * POST /api/meetings
     */
    @POST("api/meetings")
    suspend fun createMeeting(
        @Body request: CreateMeetingRequest
    ): Response<CreateMeetingResponse>

    /**
     * Get meetings available for inviting a specific user
     * GET /api/meetings/available-for-invite/{userId}
     */
    @GET("api/meetings/available-for-invite/{userId}")
    suspend fun getMeetingsAvailableForInvite(
        @Path("userId") userId: Long
    ): Response<List<MeetingResponse>>

    /**
     * Get all public meetings
     * GET /api/meetings/public
     */
    @GET("api/meetings/public")
    suspend fun getPublicMeetings(): Response<List<MeetingResponse>>

    /**
     * Get meetings created by current user
     * GET /api/meetings/my-meetings
     */
    @GET("api/meetings/my-meetings")
    suspend fun getMyMeetings(): Response<List<MeetingResponse>>

    /**
     * Get meetings where current user is a participant
     * GET /api/meetings/joined
     */
    @GET("api/meetings/joined")
    suspend fun getJoinedMeetings(): Response<List<MeetingResponse>>

    /**
     * Get meeting by ID
     * GET /api/meetings/{meetingId}
     */
    @GET("api/meetings/{meetingId}")
    suspend fun getMeetingById(
        @Path("meetingId") meetingId: Long
    ): Response<MeetingResponse>

    /**
     * Update meeting
     * PUT /api/meetings/{meetingId}
     */
    @PUT("api/meetings/{meetingId}")
    suspend fun updateMeeting(
        @Path("meetingId") meetingId: Long,
        @Body request: UpdateMeetingRequest
    ): Response<MessageResponseMeeting>

    /**
     * Delete meeting
     * DELETE /api/meetings/{meetingId}
     */
    @DELETE("api/meetings/{meetingId}")
    suspend fun deleteMeeting(
        @Path("meetingId") meetingId: Long
    ): Response<MessageResponseMeeting>

    /**
     * Kick a user from a meeting (creator only)
     * POST /api/meetings/{meetingId}/kick/{userId}
     */
    @POST("api/meetings/{meetingId}/kick/{userId}")
    suspend fun kickUser(
        @Path("meetingId") meetingId: Long,
        @Path("userId") userId: Long
    ): Response<MessageResponseMeeting>

    /**
     * Join a public meeting
     * POST /api/meetings/{meetingId}/join
     */
    @POST("api/meetings/{meetingId}/join")
    suspend fun joinMeeting(
        @Path("meetingId") meetingId: Long
    ): Response<MessageResponseMeeting>

    /**
     * Leave a meeting
     * POST /api/meetings/{meetingId}/leave
     */
    @POST("api/meetings/{meetingId}/leave")
    suspend fun leaveMeeting(
        @Path("meetingId") meetingId: Long
    ): Response<MessageResponseMeeting>

    // ============================================================================
    // USER MATCHING & INVITATIONS
    // ============================================================================

    /**
     * Get matched users for meeting criteria
     * POST /api/meetings/matched-users
     */
    @POST("api/meetings/matched-users")
    suspend fun getMatchedUsers(
        @Body request: CreateMeetingRequest
    ): Response<List<MatchedUserDto>>

    /**
     * Invite users to a private meeting
     * POST /api/meetings/{meetingId}/invite
     */
    @POST("api/meetings/{meetingId}/invite")
    suspend fun inviteUsers(
        @Path("meetingId") meetingId: Long,
        @Body request: InviteUsersRequest
    ): Response<MessageResponseMeeting>

    /**
     * Get my meeting invitations
     * GET /api/meetings/invitations
     */
    @GET("api/meetings/invitations")
    suspend fun getMyInvitations(): Response<List<MeetingInvitationDto>>

    /**
     * Respond to a meeting invitation
     * POST /api/meetings/invitations/{invitationId}/respond
     */
    @POST("api/meetings/invitations/{invitationId}/respond")
    suspend fun respondToInvitation(
        @Path("invitationId") invitationId: Long,
        @Body request: RespondToInvitationRequest
    ): Response<MessageResponseMeeting>

    @POST("api/meetings/invitations/{invitationId}/ignore")
    suspend fun ignoreInvitation(
        @Path("invitationId") invitationId: Long
    ): Response<MessageResponseMeeting>

}

// Helper response models
data class CreateMeetingResponse(
    val meetingId: Long,
    val message: String
)

data class MessageResponseMeeting(
    val message: String
)