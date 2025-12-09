package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import rs.kg.pmf.bs4s.meadow.Views.University
import rs.kg.pmf.bs4s.meadow.Views.Faculty
import rs.kg.pmf.bs4s.meadow.Views.Program
import rs.kg.pmf.bs4s.meadow.models.User

interface AcademicService {
    @GET("api/academic/universities")
    suspend fun getUniversites(
    ): List<University>

    @GET("api/academic/faculties")
    suspend fun getFaculties(
        @Query("universityId") universityId: Int
    ): List<Faculty>

    @GET("api/academic/programs")
    suspend fun getPrograms(
        @Query("facultyId") facultyId: Int
    ): List<Program>
}