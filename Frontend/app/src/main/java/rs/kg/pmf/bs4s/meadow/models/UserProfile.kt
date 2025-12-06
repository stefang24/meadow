package rs.kg.pmf.bs4s.meadow.models

data class UserProfile(
    val imePrezime: String,
    val titula: String,
    val grad: String,
    val avatarUrl: String,
    val akademskaInteresovanja: List<String>,
    val hobiInteresovanja: List<String>
)