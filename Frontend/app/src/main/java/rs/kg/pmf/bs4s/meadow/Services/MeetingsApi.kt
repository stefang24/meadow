package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.*
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingResponse
import rs.kg.pmf.bs4s.meadow.models.MeetingResponse
import rs.kg.pmf.bs4s.meadow.models.UpdateMeetingRequest

interface MeetingsApi {

    @POST("api/meetings")
    suspend fun createMeeting(
        @Body request: CreateMeetingRequest
    ): Response<CreateMeetingResponse>

    @GET("api/meetings")
    suspend fun getMeetings(): Response<List<MeetingResponse>>

    @GET("api/meetings/{id}")
    suspend fun getMeeting(
        @Path("id") meetingId: Long
    ): Response<MeetingResponse>

    @PUT("api/meetings/{id}")
    suspend fun updateMeeting(
        @Path("id") meetingId: Long,
        @Body request: UpdateMeetingRequest
    ): Response<Unit>

    @POST("api/meetings/{id}/join")
    suspend fun joinMeeting(
        @Path("id") meetingId: Long
    ): Response<Unit>

    @POST("api/meetings/{id}/leave")
    suspend fun leaveMeeting(
        @Path("id") meetingId: Long
    ): Response<Unit>

    @DELETE("api/meetings/{id}")
    suspend fun deleteMeeting(
        @Path("id") meetingId: Long
    ): Response<Unit>
}