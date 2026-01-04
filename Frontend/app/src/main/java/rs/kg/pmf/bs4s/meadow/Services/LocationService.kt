package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import rs.kg.pmf.bs4s.meadow.models.LocationDto
import rs.kg.pmf.bs4s.meadow.models.LocationResponseDto


interface LocationService {

    /**
     * Šalje trenutnu lokaciju korisnika na backend
     * Backend endpoint: POST /api/location/update
     */
    @POST("api/location/update")
    suspend fun sendLocation(@Body location: LocationDto): Response<LocationResponseDto>
//    za slanje vise lokacija odjednom
    @POST("api/location/batch")
    suspend fun sendLocationBatch(@Body locations: List<LocationDto>): Response<LocationResponseDto>

    /**
     * Opciono: Dobavi poslednju poznatu lokaciju
     */
    @GET("api/location/last")
    suspend fun getLastLocation(): Response<LocationDto>
}