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

    @SerializedName("gender")
    val gender: String?,

    @SerializedName("city")
    val city: String?,

    @SerializedName("studyLevel")
    val studyLevel: String?,

    @SerializedName("universityName")
    val universityName: String?,

    @SerializedName("universityId")
    val universityId: Long?,

    @SerializedName("facultyName")
    val facultyName: String?,

    @SerializedName("facultyId")
    val facultyId: Long?,

    @SerializedName("programName")
    val programName: String?,

    @SerializedName("programId")
    val programId: Long?,

    @SerializedName("interests")
    val interests: List<UserInterestDto>,

    @SerializedName("latitude")
    val latitude: Double,

    @SerializedName("longitude")
    val longitude: Double,

    @SerializedName("distanceInMeters")
    val distanceInMeters: Double,

    @SerializedName("lastLocationUpdate")
    val lastLocationUpdate: String?
)

data class UserInterestDto(
    @SerializedName("interestId")
    val interestId: Long,

    @SerializedName("name")
    val name: String,

    @SerializedName("category")
    val category: String
)

data class NearbyUsersResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("users")
    val users: List<NearbyUserDto>,

    @SerializedName("totalCount")
    val totalCount: Int,

    @SerializedName("filterMetadata")
    val filterMetadata: NearbyUsersFilterMetadata
)

data class NearbyUsersFilterMetadata(
    @SerializedName("availableCities")
    val availableCities: List<String>,

    @SerializedName("availableGenders")
    val availableGenders: List<String>,

    @SerializedName("availableStudyLevels")
    val availableStudyLevels: List<String>,

    @SerializedName("availableUniversities")
    val availableUniversities: List<FilterUniversityDto>,

    @SerializedName("availableFaculties")
    val availableFaculties: List<FilterFacultyDto>,

    @SerializedName("availableInterests")
    val availableInterests: List<FilterInterestDto>
)

data class FilterUniversityDto(
    @SerializedName("id")
    val id: Long,

    @SerializedName("name")
    val name: String,

    @SerializedName("userCount")
    val userCount: Int
)

data class FilterFacultyDto(
    @SerializedName("id")
    val id: Long,

    @SerializedName("name")
    val name: String,

    @SerializedName("universityId")
    val universityId: Long,

    @SerializedName("userCount")
    val userCount: Int
)

data class FilterInterestDto(
    @SerializedName("id")
    val id: Long,

    @SerializedName("name")
    val name: String,

    @SerializedName("category")
    val category: String,

    @SerializedName("userCount")
    val userCount: Int
)