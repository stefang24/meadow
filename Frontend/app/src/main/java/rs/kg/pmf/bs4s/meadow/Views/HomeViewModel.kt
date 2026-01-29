package rs.kg.pmf.bs4s.meadow.Views

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.Services.RecommendationService
import rs.kg.pmf.bs4s.meadow.models.RecommendedUserDto

private const val TAG = "HomeViewModel"

sealed class RecommendationState {
    object Initial : RecommendationState()
    object Loading : RecommendationState()
    data class Success(val recommendations: List<RecommendedUserDto>) : RecommendationState()
    data class Error(val message: String) : RecommendationState()
    object NoEmbeddings : RecommendationState() // User hasn't completed profile/interests
    object Empty : RecommendationState() // No recommendations found
}

data class HomeUiState(
    val recommendationState: RecommendationState = RecommendationState.Initial,
    val isRefreshing: Boolean = false
)

class HomeViewModel(
    private val recommendationService: RecommendationService
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        loadRecommendations()
    }

    fun loadRecommendations() {
        if (_uiState.value.recommendationState is RecommendationState.Loading) {
            Log.d(TAG, "⏸️ Already loading, skipping")
            return
        }

        viewModelScope.launch {
            Log.d(TAG, "🔄 Loading recommendations")
            _uiState.update { it.copy(recommendationState = RecommendationState.Loading) }

            // First check if user has embeddings
            val embeddingStatus = recommendationService.checkEmbeddingStatus()

            if (embeddingStatus.isFailure) {
                Log.e(TAG, "❌ Failed to check embedding status")
                _uiState.update {
                    it.copy(
                        recommendationState = RecommendationState.Error(
                            "Greška pri proveri profila"
                        )
                    )
                }
                return@launch
            }

            val hasEmbeddings = embeddingStatus.getOrNull()?.hasEmbeddings ?: false

            if (!hasEmbeddings) {
                Log.d(TAG, "⚠️ User has no embeddings yet")
                _uiState.update {
                    it.copy(recommendationState = RecommendationState.NoEmbeddings)
                }
                return@launch
            }

            // Fetch recommendations
            val result = recommendationService.getRecommendations(limit = 20)

            result.fold(
                onSuccess = { response ->
                    Log.d(TAG, "✅ Successfully loaded ${response.recommendations.size} recommendations")

                    if (response.recommendations.isEmpty()) {
                        _uiState.update {
                            it.copy(recommendationState = RecommendationState.Empty)
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                recommendationState = RecommendationState.Success(
                                    recommendations = response.recommendations
                                )
                            )
                        }
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "❌ Error loading recommendations: ${error.message}")
                    _uiState.update {
                        it.copy(
                            recommendationState = RecommendationState.Error(
                                message = error.message ?: "Nepoznata greška"
                            )
                        )
                    }
                }
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            Log.d(TAG, "🔄 Refreshing recommendations")
            _uiState.update { it.copy(isRefreshing = true) }

            val result = recommendationService.getRecommendations(limit = 20)

            result.fold(
                onSuccess = { response ->
                    _uiState.update {
                        it.copy(
                            recommendationState = if (response.recommendations.isEmpty()) {
                                RecommendationState.Empty
                            } else {
                                RecommendationState.Success(response.recommendations)
                            },
                            isRefreshing = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            recommendationState = RecommendationState.Error(
                                error.message ?: "Greška pri osvežavanju"
                            ),
                            isRefreshing = false
                        )
                    }
                }
            )
        }
    }

    fun retryLoading() {
        Log.d(TAG, "🔁 Retrying to load recommendations")
        loadRecommendations()
    }
}