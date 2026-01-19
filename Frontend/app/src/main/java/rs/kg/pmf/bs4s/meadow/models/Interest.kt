package rs.kg.pmf.bs4s.meadow.models
import com.google.gson.annotations.SerializedName

data class Interest(
    @SerializedName("Id") val id: Long,
    @SerializedName("Name") val name: String,
    @SerializedName("Category") val category: String,
    @SerializedName("UserInterests") val userInterests: List<Any>? = emptyList()
)