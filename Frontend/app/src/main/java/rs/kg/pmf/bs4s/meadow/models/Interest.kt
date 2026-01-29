package rs.kg.pmf.bs4s.meadow.models
import com.google.gson.annotations.SerializedName

data class Interest(
    val id: Long,
    val name: String,
    val category: String,
    val iconUrl: String?,
    val userInterests: List<UserInterest> = emptyList()
)