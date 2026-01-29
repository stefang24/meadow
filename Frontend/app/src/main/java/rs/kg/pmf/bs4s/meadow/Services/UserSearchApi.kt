package rs.kg.pmf.bs4s.meadow.Services

import rs.kg.pmf.bs4s.meadow.models.UserSearchResponseDto
import rs.kg.pmf.bs4s.meadow.models.PaginationResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface UserSearchApi {

    @GET("api/user/search")
    suspend fun searchUsers(
        @Query("SearchTerm") searchTerm: String?,
        @Query("Cities") cities: List<String>?,
        @Query("Genders") genders: List<String>?,
        @Query("StudyLevels") studyLevels: List<String>?,
        @Query("UniversityIds") universityIds: List<Long>?,
        @Query("FacultyNames") facultyNames: List<String>?,
        @Query("InterestNames") interestNames: List<String>?,
        @Query("ActivityTypes") activityTypes: List<String>?,
        @Query("pageNumber") pageNumber: Int,
        @Query("pageSize") pageSize: Int
    ): PaginationResponse<UserSearchResponseDto>
}