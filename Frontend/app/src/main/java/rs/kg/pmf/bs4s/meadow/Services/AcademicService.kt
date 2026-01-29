package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import rs.kg.pmf.bs4s.meadow.Views.University
import rs.kg.pmf.bs4s.meadow.Views.Faculty
import rs.kg.pmf.bs4s.meadow.Views.Program
import rs.kg.pmf.bs4s.meadow.models.User

interface AcademicService {
    @GET("api/university/")
    suspend fun getUniversites(
    ): List<University>

    @GET("api/faculty/by-university/{universityId}")
    suspend fun getFaculties(
        @Path("universityId") universityId: Int
    ): List<Faculty>

    @GET("api/program/by-faculty/{facultyId}")
    suspend fun getPrograms(
        @Path("facultyId") facultyId: Int
    ): List<Program>
}