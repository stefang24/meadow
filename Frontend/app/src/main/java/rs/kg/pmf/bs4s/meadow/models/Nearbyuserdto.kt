package rs.kg.pmf.bs4s.meadow.models

import com.google.gson.annotations.SerializedName

data class NearbyUserDto(
    @SerializedName("userId")
    val userId: Long,

    @SerializedName("firstName")
    val firstName: String?,

    @SerializedName("lastName")
    val lastName: String?,

    @SerializedName("picture")
    val picture: String?,

    @SerializedName("latitude")
    val latitude: Double,

    @SerializedName("longitude")
    val longitude: Double,

    @SerializedName("distanceInMeters")
    val distanceInMeters: Double
)

data class NearbyUsersResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("users")
    val users: List<NearbyUserDto>,

    @SerializedName("totalCount")
    val totalCount: Int
)