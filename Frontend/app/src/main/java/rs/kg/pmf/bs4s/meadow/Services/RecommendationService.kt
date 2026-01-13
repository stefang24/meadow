package rs.kg.pmf.bs4s.meadow.Services

import android.util.Log
import rs.kg.pmf.bs4s.meadow.models.RecommendUsersRequestDto
import rs.kg.pmf.bs4s.meadow.models.RecommendUsersResponseDto
import rs.kg.pmf.bs4s.meadow.models.EmbeddingStatusDto

private const val TAG = "RecommendationService"

class RecommendationService(
    private val recommendationApi: RecommendationApi
) {
    /**
     * Get personalized recommendations for the authenticated user
     * @param limit Number of recommendations to fetch (default 20)
     * @return Response with recommendations or null on error
     */
    suspend fun getRecommendations(limit: Int = 20): Result<RecommendUsersResponseDto> {
        return try {
            val request = RecommendUsersRequestDto(
                userId = null, // Backend extracts from JWT
                filters = null, // No filters for now (as per Figma)
                limit = limit
            )

            Log.d(TAG, "🔍 Fetching recommendations with limit: $limit")
            val response = recommendationApi.getRecommendedUsers(request)

            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                Log.d(TAG, "✅ Got ${data.recommendations.size} recommendations")
                Result.success(data)
            } else {
                val errorMsg = "Failed to get recommendations: ${response.code()}"
                Log.e(TAG, "❌ $errorMsg")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error fetching recommendations", e)
            Result.failure(e)
        }
    }

    /**
     * Check if user has embeddings
     */
    suspend fun checkEmbeddingStatus(): Result<EmbeddingStatusDto> {
        return try {
            Log.d(TAG, "🔍 Checking embedding status")
            val response = recommendationApi.getEmbeddingStatus()

            if (response.isSuccessful && response.body() != null) {
                val status = response.body()!!
                Log.d(TAG, "✅ Embedding status: hasEmbeddings=${status.hasEmbeddings}")
                Result.success(status)
            } else {
                val errorMsg = "Failed to check embedding status: ${response.code()}"
                Log.e(TAG, "❌ $errorMsg")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error checking embedding status", e)
            Result.failure(e)
        }
    }

    /**
     * Trigger embedding generation for current user
     */
    suspend fun generateEmbeddings(): Result<Boolean> {
        return try {
            Log.d(TAG, "🔄 Triggering embedding generation")
            val response = recommendationApi.generateEmbedding()

            if (response.isSuccessful) {
                Log.d(TAG, "✅ Embeddings generation triggered")
                Result.success(true)
            } else {
                val errorMsg = "Failed to generate embeddings: ${response.code()}"
                Log.e(TAG, "❌ $errorMsg")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error generating embeddings", e)
            Result.failure(e)
        }
    }
}