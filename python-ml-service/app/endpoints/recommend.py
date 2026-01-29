from fastapi import APIRouter, HTTPException, status
from app.models.schemas import RecommendUsersRequest, RecommendUsersResponse
from app.services.recommendation_service import recommendation_service

router = APIRouter()

@router.post("/users", response_model=RecommendUsersResponse)
async def recommend_users(request: RecommendUsersRequest):
    """
    Get user recommendations based on vector similarity and business rules
    
    Mandatory filters (applied automatically):
    - Excludes the requesting user
    - Requires both users to have embeddings
    
    Optional filters:
    - city: Filter by city
    - faculty: Filter by faculty name
    - gender: Filter by gender
    - study_level: Filter by study level (e.g., "OAS2")
    
    Scoring:
    - 70% vector similarity (interest matching)
    - 30% business rules (city, faculty, study level, university)
    
    Returns ranked list of recommended users with:
    - similarity_score: Interest similarity (0-1)
    - final_score: Combined score (0-1)
    - match_reasons: Human-readable reasons for the match
    """
    try:
        # Get recommendations
        recommendations = await recommendation_service.get_recommendations(request)
        
        return RecommendUsersResponse(
            user_id=request.user_id,
            recommendations=recommendations,
            total_found=len(recommendations)
        )
    
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to get recommendations: {str(e)}"
        )

@router.get("/test")
async def test_recommendations():
    """Quick test endpoint to verify recommendations are working"""
    return {
        "status": "ok",
        "message": "Recommendation service is running",
        "available_endpoints": [
            "POST /api/recommend/users - Get recommendations"
        ]
    }