package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Path
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingRequest
import rs.kg.pmf.bs4s.meadow.models.CreateMeetingResponse

interface MeetingsApi {

    @POST("api/meetings")
    suspend fun createMeeting(
        @Body request: CreateMeetingRequest
    ): Response<CreateMeetingResponse>

    // (opciono – za kasnije)
    // @POST("api/meetings/{id}/join")
    // suspend fun joinMeeting(@Path("id") meetingId: Long): Response<Unit>

    // @POST("api/meetings/{id}/leave")
    // suspend fun leaveMeeting(@Path("id") meetingId: Long): Response<Unit>
}
