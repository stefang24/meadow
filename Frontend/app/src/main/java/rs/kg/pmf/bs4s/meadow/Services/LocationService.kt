package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import rs.kg.pmf.bs4s.meadow.models.LocationDto
import rs.kg.pmf.bs4s.meadow.models.LocationResponseDto

interface LocationService {

    @POST("api/user/update-location")
    suspend fun sendLocation(@Body location: LocationDto): Response<LocationResponseDto>

    @POST("api/user/location/batch")
    suspend fun sendLocationBatch(@Body locations: List<LocationDto>): Response<LocationResponseDto>

    @GET("api/user/location/last")
    suspend fun getLastLocation(): Response<LocationDto>
}