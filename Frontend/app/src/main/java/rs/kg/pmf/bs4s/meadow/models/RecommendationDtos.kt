package rs.kg.pmf.bs4s.meadow.models

import com.google.gson.annotations.SerializedName

data class RecommendUsersRequestDto(
    @SerializedName("userId")
    val userId: Long? = null,
    val filters: RecommendationFiltersDto? = null,
    val limit: Int = 20
)

data class RecommendationFiltersDto(
    val city: String? = null,
    val faculty: String? = null,
    val gender: String? = null,
    @SerializedName("studyLevel")
    val studyLevel: String? = null,
    @SerializedName("minStudyYear")
    val minStudyYear: Int? = null,
    @SerializedName("maxStudyYear")
    val maxStudyYear: Int? = null
)

data class RecommendUsersResponseDto(
    @SerializedName("userId")
    val userId: Long,
    val recommendations: List<RecommendedUserDto>,
    @SerializedName("totalFound")
    val totalFound: Int
)

data class RecommendedUserDto(
    val id: Long,
    @SerializedName("firstName")
    val firstName: String = "",
    @SerializedName("lastName")
    val lastName: String = "",
    val city: String = "",
    val gender: String = "",
    @SerializedName("studyLevel")
    val studyLevel: String = "",
    @SerializedName("studyProgramName")
    val studyProgramName: String = "",
    @SerializedName("facultyName")
    val facultyName: String = "",
    @SerializedName("universityName")
    val universityName: String = "",
    val picture: String? = null,
    val interests: List<RecommendedUserInterestDto> = emptyList(),
    @SerializedName("similarityScore")
    val similarityScore: Double = 0.0,
    @SerializedName("finalScore")
    val finalScore: Double = 0.0,
    @SerializedName("matchReasons")
    val matchReasons: List<String> = emptyList()
)

data class RecommendedUserInterestDto(
    val id: Long,
    val name: String = "",
    val category: String = ""
)

data class EmbeddingStatusDto(
    @SerializedName("user_id")
    val userId: Long,

    @SerializedName("has_embeddings")
    val hasEmbeddings: Boolean,

    @SerializedName("embedding_version")
    val embeddingVersion: String? = null,

    @SerializedName("created_at")
    val createdAt: String? = null,

    @SerializedName("updated_at")
    val updatedAt: String? = null,

    val message: String? = null
)