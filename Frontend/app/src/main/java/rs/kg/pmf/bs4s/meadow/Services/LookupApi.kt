package rs.kg.pmf.bs4s.meadow.Services

import rs.kg.pmf.bs4s.meadow.models.*
import retrofit2.http.GET
import retrofit2.http.Query

interface LookupApi {

    @GET("api/lookup/universities")
    suspend fun getUniversities(): List<LookupDto>

    @GET("api/lookup/faculties")
    suspend fun getFaculties(): List<LookupDto>

    @GET("api/lookup/cities")
    suspend fun getCities(): List<String>

    @GET("api/lookup/studylevels")
    suspend fun getStudyLevels(): List<String>

    @GET("api/lookup/genders")
    suspend fun getGenders(): List<String>

    @GET("api/lookup/interests")
    suspend fun searchInterests(
        @Query("searchTerm") searchTerm: String,
        @Query("pageNumber") pageNumber: Int,
        @Query("pageSize") pageSize: Int
    ): PaginationResponse<InterestLookupDto>

    @GET("api/lookup/activity-types")
    suspend fun getActivityTypes(): List<LookupDto>

    @GET("api/lookup/interests")
    suspend fun getInterestsSimple(): List<LookupDto>

}