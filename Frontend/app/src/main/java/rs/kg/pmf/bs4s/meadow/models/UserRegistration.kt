package rs.kg.pmf.bs4s.meadow.models


data class UserRegistration(val id:Int=0,val email: String="",val password:String="")

data class UserRegistrationResponse(
    val success: Boolean,
    val message: String,
    val id:Long,
    val email: String
)