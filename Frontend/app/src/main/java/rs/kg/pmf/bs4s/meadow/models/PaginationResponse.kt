package rs.kg.pmf.bs4s.meadow.models

data class PaginationResponse<T>(
    val items: List<T>,
    val currentPage: Int,
    val pageSize: Int,
    val totalCount: Int
)