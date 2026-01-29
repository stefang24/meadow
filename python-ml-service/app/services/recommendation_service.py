import numpy as np
from typing import List, Optional, Dict
from fastapi import HTTPException, status
from app.database import db
from app.config import settings
from app.models.schemas import RecommendUsersRequest, RecommendedUser, Interest

class RecommendationService:
    def __init__(self):
        # Minimum similarity threshold for valid recommendations
        self.MIN_SIMILARITY_THRESHOLD = 0.05
    
    def _calculate_study_level_proximity(self, user_level: str, candidate_level: str) -> float:
        """
        Calculate proximity between study levels
        OAS1-OAS6, MAS1-MAS2, DAS1-DAS3
        Returns 1.0 if within 1 year, 0.5 if within 2 years, 0.0 otherwise
        """
        try:
            # Extract level type and year
            def parse_level(level: str):
                level_type = level[:3]  # OAS, MAS, DAS
                year = int(level[3:])
                return level_type, year
            
            user_type, user_year = parse_level(user_level)
            cand_type, cand_year = parse_level(candidate_level)
            
            # Different degree types = no proximity bonus
            if user_type != cand_type:
                return 0.0
            
            # Same type, check year difference
            year_diff = abs(user_year - cand_year)
            if year_diff == 0:
                return 1.0  # Same year
            elif year_diff == 1:
                return 1.0  # Within 1 year
            elif year_diff == 2:
                return 0.5  # Within 2 years
            else:
                return 0.0
        except Exception as e:
            print(f"[RecommendationService] Error calculating study level proximity: {e}")
            return 0.0
    
    def _calculate_business_boost(self, user_profile: Dict, candidate: Dict) -> float:
        """
        Calculate business rule boost based on:
        - Same city: +40%
        - Same faculty: +30%
        - Study level proximity: +20%
        - Same university: +10%
        """
        boost = 0.0
        
        try:
            # Same city (highest priority for meetups)
            if user_profile.get("city") == candidate.get("city"):
                boost += settings.same_city_boost
            
            # Same faculty
            if user_profile.get("facultyName") == candidate.get("facultyName"):
                boost += settings.same_faculty_boost
            
            # Study level proximity
            if user_profile.get("studyLevel") and candidate.get("studyLevel"):
                level_proximity = self._calculate_study_level_proximity(
                    user_profile["studyLevel"], 
                    candidate["studyLevel"]
                )
                boost += level_proximity * settings.study_level_proximity_boost
            
            # Same university (but different faculty)
            if (user_profile.get("universityName") == candidate.get("universityName") and 
                user_profile.get("facultyName") != candidate.get("facultyName")):
                boost += settings.same_university_boost
        except Exception as e:
            print(f"[RecommendationService] Error calculating business boost: {e}")
        
        return boost
    
    def _generate_match_reasons(self, user_profile: Dict, candidate: Dict, 
                                similarity_score: float) -> List[str]:
        """Generate human-readable match reasons"""
        reasons = []
        
        try:
            # Similarity-based reason
            if similarity_score > 0.8:
                reasons.append("Veoma slični interesi")
            elif similarity_score > 0.6:
                reasons.append("Slični interesi")
            
            # Location-based reasons
            if user_profile.get("city") == candidate.get("city"):
                reasons.append(f"Isti grad: {user_profile['city']}")
            
            # Academic reasons
            if user_profile.get("facultyName") == candidate.get("facultyName"):
                reasons.append(f"Isti fakultet: {user_profile['facultyName']}")
            elif user_profile.get("universityName") == candidate.get("universityName"):
                reasons.append(f"Isti univerzitet: {user_profile['universityName']}")
            
            # Study level
            if user_profile.get("studyLevel") and candidate.get("studyLevel"):
                level_proximity = self._calculate_study_level_proximity(
                    user_profile["studyLevel"], 
                    candidate["studyLevel"]
                )
                if level_proximity == 1.0:
                    reasons.append("Ista godina studija")
                elif level_proximity == 0.5:
                    reasons.append("Slična godina studija")
            
            # If no specific reasons, add generic one
            if not reasons:
                reasons.append("Kompatibilni profil")
        except Exception as e:
            print(f"[RecommendationService] Error generating match reasons: {e}")
            reasons = ["Kompatibilni profil"]
        
        return reasons
    
    def _is_zero_vector(self, embedding) -> bool:
        """Check if embedding is a zero vector or None"""
        if embedding is None:
            return True
        
        try:
            # Handle different data types from PostgreSQL
            if isinstance(embedding, str):
                # Parse string representation: '[0.1, 0.2, ...]'
                embedding = embedding.strip('[]').split(',')
                embedding_array = np.array([float(x) for x in embedding], dtype=np.float32)
            elif isinstance(embedding, list):
                embedding_array = np.array(embedding, dtype=np.float32)
            elif isinstance(embedding, bytes):
                embedding_array = np.frombuffer(embedding, dtype=np.float32)
            else:
                print(f"[RecommendationService] Unknown embedding type: {type(embedding)}")
                return True
            
            # Check if all values are zero (with tolerance for floating point)
            is_zero = np.allclose(embedding_array, 0, atol=1e-8)
            
            if is_zero:
                print(f"[RecommendationService] Detected zero vector")
            
            return is_zero
        except Exception as e:
            print(f"[RecommendationService] Error checking zero vector: {e}")
            import traceback
            print(f"[RecommendationService] Traceback: {traceback.format_exc()}")
            return True
    
    async def get_recommendations(self, request: RecommendUsersRequest) -> List[RecommendedUser]:
        """
        Get recommendations for a user using vector similarity + business rules
        """
        user_id = request.user_id
        filters = request.filters
        limit = request.limit
        
        print(f"[RecommendationService] ========================================")
        print(f"[RecommendationService] 🔍 Getting recommendations for user {user_id}")
        print(f"[RecommendationService] Limit: {limit}, Filters: {filters}")
        
        try:
            # 1. Fetch user profile and embedding
            user_query = """
            SELECT 
                u."Id" as id,
                u."FirstName" as "firstName",
                u."LastName" as "lastName",
                u."City" as city,
                u."Gender" as gender,
                u."StudyLevel" as "studyLevel",
                sp."Name" as "studyProgramName",
                f."Name" as "facultyName",
                uni."Name" as "universityName",
                ue.interest_embedding
            FROM "Users" u
            LEFT JOIN "FacultyStudyPrograms" fsp ON u."FacultyStudyProgramId" = fsp."Id"
            LEFT JOIN "StudyPrograms" sp ON fsp."StudyProgramId" = sp."Id"
            LEFT JOIN "Faculties" f ON fsp."FacultyId" = f."Id"
            LEFT JOIN "Universities" uni ON f."UniversityId" = uni."Id"
            LEFT JOIN user_embeddings ue ON u."Id" = ue.user_id
            WHERE u."Id" = $1
            """
            
            user_row = await db.fetch_one(user_query, user_id)
            if not user_row:
                print(f"[RecommendationService] ❌ User {user_id} not found")
                raise HTTPException(
                    status_code=status.HTTP_404_NOT_FOUND,
                    detail=f"User with ID {user_id} not found"
                )
            
            user_profile = dict(user_row)
            user_embedding = user_profile.get("interest_embedding")
            
            print(f"[RecommendationService] 📊 User profile loaded: {user_profile.get('firstName')} {user_profile.get('lastName')}")
            print(f"[RecommendationService] 🎯 Has embedding: {user_embedding is not None}")
            
            # ✅ CRITICAL FIX: Reject requests from users with zero vectors
            if self._is_zero_vector(user_embedding):
                print(f"[RecommendationService] ❌ User {user_id} has no valid embedding (zero vector or null)")
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="User has no interests selected. Please select interests to get recommendations."
                )
            
            print(f"[RecommendationService] ✅ User has valid embedding")
            
            # 2. Build SQL filters for hard constraints
            filter_conditions = []
            filter_params = [user_embedding, user_id]
            param_count = 2
            
            # Exclude self
            filter_conditions.append(f'u."Id" != ${param_count}')
            
            # ✅ Exclude candidates with NULL embeddings
            filter_conditions.append("ue.interest_embedding IS NOT NULL")
            
            # Apply optional filters
            if filters:
                if filters.city:
                    param_count += 1
                    filter_conditions.append(f'u."City" = ${param_count}')
                    filter_params.append(filters.city)
                
                if filters.faculty:
                    param_count += 1
                    filter_conditions.append(f'f."Name" = ${param_count}')
                    filter_params.append(filters.faculty)
                
                if filters.gender:
                    param_count += 1
                    filter_conditions.append(f'u."Gender" = ${param_count}')
                    filter_params.append(filters.gender)
                
                if filters.study_level:
                    param_count += 1
                    filter_conditions.append(f'u."StudyLevel" = ${param_count}')
                    filter_params.append(filters.study_level)
            
            where_clause = " AND ".join(filter_conditions)
            
            print(f"[RecommendationService] 🔎 Executing vector search query...")
            
            # 3. Execute vector similarity search with pgvector
            candidates_query = f"""
            SELECT 
                u."Id" as id,
                u."FirstName" as "firstName",
                u."LastName" as "lastName",
                u."City" as city,
                u."Gender" as gender,
                u."StudyLevel" as "studyLevel",
                sp."Name" as "studyProgramName",
                f."Name" as "facultyName",
                uni."Name" as "universityName",
                1 - (ue.interest_embedding <=> $1::vector) as similarity_score
            FROM "Users" u
            LEFT JOIN "FacultyStudyPrograms" fsp ON u."FacultyStudyProgramId" = fsp."Id"
            LEFT JOIN "StudyPrograms" sp ON fsp."StudyProgramId" = sp."Id"
            LEFT JOIN "Faculties" f ON fsp."FacultyId" = f."Id"
            LEFT JOIN "Universities" uni ON f."UniversityId" = uni."Id"
            JOIN user_embeddings ue ON u."Id" = ue.user_id
            WHERE {where_clause}
            ORDER BY ue.interest_embedding <=> $1::vector
            LIMIT {limit * 3}
            """
            
            candidates = await db.fetch_all(candidates_query, *filter_params)
            
            print(f"[RecommendationService] 📊 Found {len(candidates)} candidates")
            
            if not candidates:
                print(f"[RecommendationService] ⚠️ No candidates found for user {user_id}")
                return []
            
            # 4. Apply business rule boosts and re-rank
            scored_candidates = []
            for candidate in candidates:
                candidate_dict = dict(candidate)
                
                # Vector similarity (0-1)
                similarity_score = float(candidate_dict.get("similarity_score", 0.0))
                
                # Skip candidates with zero vectors (they'll have very low similarity)
                if similarity_score < 0.01:
                    print(f"[RecommendationService] ⏭️ Skipping candidate {candidate_dict.get('id')} (similarity too low: {similarity_score})")
                    continue
                
                # Business boost (0-1)
                business_boost = self._calculate_business_boost(user_profile, candidate_dict)
                
                # Final score: weighted combination
                final_score = (
                    settings.vector_similarity_weight * similarity_score +
                    settings.business_rules_weight * business_boost
                )
                
                candidate_dict["similarity_score"] = similarity_score
                candidate_dict["final_score"] = final_score
                
                scored_candidates.append(candidate_dict)
            
            print(f"[RecommendationService] 📊 Scored {len(scored_candidates)} candidates after filtering")
            
            if not scored_candidates:
                print(f"[RecommendationService] ⚠️ No valid scored candidates")
                return []
            
            # 5. Sort by final score and take top results
            scored_candidates.sort(key=lambda x: x["final_score"], reverse=True)
            top_candidates = scored_candidates[:limit]
            
            print(f"[RecommendationService] 🏆 Selected top {len(top_candidates)} candidates")
            
            # 6. Fetch interests for each candidate
            recommendations = []
            for candidate in top_candidates:
                try:
                    # Fetch interests
                    interests_query = """
                    SELECT 
                        i."Id" as id,
                        i."Name" as "name",
                        i."Category" as "category"
                    FROM "UserInterests" ui
                    JOIN "Interests" i ON ui."InterestId" = i."Id"
                    WHERE ui."UserId" = $1
                    """
                    interests_rows = await db.fetch_all(interests_query, candidate["id"])
                    interests = [
                        Interest(id=row["id"], name=row["name"], category=row["category"])
                        for row in interests_rows
                    ]

                    picture_query = 'SELECT "Picture" FROM "Users" WHERE "Id" = $1'
                    picture_row = await db.fetch_one(picture_query, candidate["id"])
                    profile_picture = picture_row["Picture"] if picture_row else None
                    
                    # Generate match reasons
                    match_reasons = self._generate_match_reasons(
                        user_profile, 
                        candidate, 
                        candidate["similarity_score"]
                    )
                    
                    # Create RecommendedUser object
                    recommended_user = RecommendedUser(
                        id=candidate["id"],
                        first_name=candidate.get("firstName", ""),
                        last_name=candidate.get("lastName", ""),
                        city=candidate.get("city", ""),
                        gender=candidate.get("gender", ""),
                        study_level=candidate.get("studyLevel", ""),
                        study_program_name=candidate.get("studyProgramName", ""),
                        faculty_name=candidate.get("facultyName", ""),
                        university_name=candidate.get("universityName", ""),
                        picture=profile_picture,
                        interests=interests,
                        similarity_score=round(candidate["similarity_score"], 3),
                        final_score=round(candidate["final_score"], 3),
                        match_reasons=match_reasons
                    )
                    
                    recommendations.append(recommended_user)
                except Exception as e:
                    print(f"[RecommendationService] ⚠️ Error processing candidate {candidate.get('id')}: {e}")
                    continue
            
            print(f"[RecommendationService] ✅ Successfully generated {len(recommendations)} recommendations")
            print(f"[RecommendationService] ========================================")
            
            return recommendations
        
        except HTTPException:
            # Re-raise HTTP exceptions (like 400, 404)
            raise
        except Exception as e:
            print(f"[RecommendationService] ❌ CRITICAL ERROR: {str(e)}")
            print(f"[RecommendationService] Error type: {type(e).__name__}")
            import traceback
            print(f"[RecommendationService] Traceback:\n{traceback.format_exc()}")
            raise HTTPException(
                status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
                detail=f"Failed to get recommendations: {str(e)}"
            )

# Global instance
recommendation_service = RecommendationService()