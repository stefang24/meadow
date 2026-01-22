package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.*

interface NotificationApiService {

    @POST("api/notification/register-token")
    suspend fun registerFcmToken(
        @Body request: Map<String, String>
    ): Response<Map<String, Any>>

    @POST("api/notification/unregister-token")
    suspend fun unregisterFcmToken(
        @Body request: Map<String, String>
    ): Response<Map<String, Any>>

    @POST("api/notification/test")
    suspend fun sendTestNotification(): Response<Map<String, Any>>

    @GET("api/notification/my-devices")
    suspend fun getMyDevices(): Response<Map<String, Any>>
}