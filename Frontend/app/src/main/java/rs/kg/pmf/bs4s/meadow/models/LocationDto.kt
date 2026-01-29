package rs.kg.pmf.bs4s.meadow.models

import com.google.gson.annotations.SerializedName

/**
 * Model za slanje lokacije na backend
 */
data class LocationDto(
    @SerializedName("latitude")
    val latitude: Double,

    @SerializedName("longitude")
    val longitude: Double,

    @SerializedName("timestamp")
    val timestamp: Long,

    @SerializedName("accuracy")
    val accuracy: Float? = null,

    @SerializedName("altitude")
    val altitude: Double? = null,

    @SerializedName("speed")
    val speed: Float? = null
)

/**
 * Response model od backend-a nakon slanja lokacije
 */
data class LocationResponseDto(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("lastUpdate")
    val lastUpdate: String? = null
)