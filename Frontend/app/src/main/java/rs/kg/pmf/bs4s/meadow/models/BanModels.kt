package rs.kg.pmf.bs4s.meadow.models

import com.google.gson.annotations.SerializedName

data class LoginBanResponse(
    @SerializedName("isBanned") val isBanned: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("ban") val ban: BanDetails,
    @SerializedName("reportCount") val reportCount: Int,
    @SerializedName("canAppeal") val canAppeal: Boolean,
    @SerializedName("hasPendingAppeal") val hasPendingAppeal: Boolean,
    @SerializedName("unbanRequest") val unbanRequest: UnbanRequestDetails?
)

data class BanDetails(
    @SerializedName("banId") val banId: Long?,
    @SerializedName("reason") val reason: String,
    @SerializedName("banType") val banType: String?,
    @SerializedName("bannedAt") val bannedAt: String?,
    @SerializedName("expiresAt") val expiresAt: String?,
    @SerializedName("isPermanent") val isPermanent: Boolean
)

data class UnbanRequestDetails(
    @SerializedName("requestId") val requestId: Long,
    @SerializedName("requestedAt") val requestedAt: String,
    @SerializedName("status") val status: String
)