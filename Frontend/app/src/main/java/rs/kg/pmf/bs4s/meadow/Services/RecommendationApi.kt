package rs.kg.pmf.bs4s.meadow.Services

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import rs.kg.pmf.bs4s.meadow.models.EmbeddingStatusDto
import rs.kg.pmf.bs4s.meadow.models.RecommendUsersRequestDto
import rs.kg.pmf.bs4s.meadow.models.RecommendUsersResponseDto

interface RecommendationApi {

    /**
     * Get personalized user recommendations
     * Requires authentication - userId is extracted from JWT token
     */
    @POST("api/ml-service/recommend/users")
    suspend fun getRecommendedUsers(
        @Body request: RecommendUsersRequestDto
    ): Response<RecommendUsersResponseDto>

    /**
     * Check if current user has embeddings generated
     * Requires authentication
     */
    @GET("api/ml-service/embeddings/status")
    suspend fun getEmbeddingStatus(): Response<EmbeddingStatusDto>

    /**
     * Manually trigger embedding generation for current user
     * Requires authentication
     */
    @POST("api/ml-service/embeddings/generate")
    suspend fun generateEmbedding(): Response<Map<String, Any>>
}