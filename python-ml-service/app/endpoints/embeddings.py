from fastapi import APIRouter, HTTPException, status
from app.models.schemas import (
    GenerateEmbeddingRequest, GenerateEmbeddingResponse,
    BatchGenerateRequest, BatchGenerateResponse,
    UserProfile
)
from app.services.embedding_generator import embedding_generator
from app.database import db
from typing import List
import numpy as np

router = APIRouter()

async def fetch_user_profile(user_id: int) -> UserProfile:
    """Fetch user profile with interests from database"""
    query = """
    SELECT 
        u."Id" as id,
        u."FirstName" as "firstName",
        u."LastName" as "lastName",
        u."City" as city,
        u."Gender" as gender,
        u."StudyLevel" as "studyLevel",
        sp."Name" as "studyProgramName",
        f."Name" as "facultyName",
        uni."Name" as "universityName"
    FROM "Users" u
    LEFT JOIN "FacultyStudyPrograms" fsp ON u."FacultyStudyProgramId" = fsp."Id"
    LEFT JOIN "StudyPrograms" sp ON fsp."StudyProgramId" = sp."Id"
    LEFT JOIN "Faculties" f ON fsp."FacultyId" = f."Id"
    LEFT JOIN "Universities" uni ON f."UniversityId" = uni."Id"
    WHERE u."Id" = $1
    """
    
    user_row = await db.fetch_one(query, user_id)
    if not user_row:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"User with ID {user_id} not found"
        )
    
    # Fetch user interests
    interests_query = """
    SELECT 
        i."Id" as id,
        i."Name" as "name",
        i."Category" as "category"
    FROM "UserInterests" ui
    JOIN "Interests" i ON ui."InterestId" = i."Id"
    WHERE ui."UserId" = $1
    """
    
    interests_rows = await db.fetch_all(interests_query, user_id)
    interests = [
        {"id": row["id"], "name": row["name"], "category": row["category"]}
        for row in interests_rows
    ]
    
    # Convert to UserProfile
    user_data = dict(user_row)
    user_data["interests"] = interests
    
    return UserProfile(**user_data)

def _is_zero_vector(embedding) -> bool:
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
            print(f"[EmbeddingStatus] Unknown embedding type: {type(embedding)}")
            return True
        
        # Check if all values are zero (with small tolerance for floating point)
        is_zero = np.allclose(embedding_array, 0, atol=1e-8)
        
        if is_zero:
            print(f"[EmbeddingStatus] Detected zero vector")
        
        return is_zero
    except Exception as e:
        print(f"[EmbeddingStatus] Error checking zero vector: {e}")
        import traceback
        print(f"[EmbeddingStatus] Traceback: {traceback.format_exc()}")
        return True

@router.post("/generate/{user_id}", response_model=GenerateEmbeddingResponse)
async def generate_single_user_embedding(user_id: int):
    """
    Generate embeddings for a single user
    Use this endpoint when:
    - User registers (after email verification)
    - User updates their interests
    """
    try:
        # Fetch user profile
        user_profile = await fetch_user_profile(user_id)
        
        # Generate embeddings
        embeddings = await embedding_generator.generate_user_embeddings(user_profile)
        
        # Save to database
        await embedding_generator.save_embeddings_to_db(user_id, embeddings)
        
        return GenerateEmbeddingResponse(
            user_id=user_id,
            success=True,
            message="Embeddings generated successfully",
            embedding_version=embeddings.get("embedding_version", "v1.0")
        )
    
    except HTTPException:
        raise
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to generate embeddings: {str(e)}"
        )

@router.post("/batch-generate", response_model=BatchGenerateResponse)
async def batch_generate_embeddings(request: BatchGenerateRequest):
    """
    Generate embeddings for multiple users or all users
    Use this endpoint for:
    - Initial setup (seeding 60 users)
    - Bulk regeneration after model updates
    """
    try:
        # Get user IDs
        if request.user_ids:
            user_ids = request.user_ids
        else:
            # Get all users
           query = 'SELECT "Id" as id FROM "Users"'
           rows = await db.fetch_all(query)
           user_ids = [row["id"] for row in rows]
        
        total_users = len(user_ids)
        successful = 0
        failed = 0
        failed_user_ids = []
        
        print(f"Starting batch embedding generation for {total_users} users...")
        
        for idx, user_id in enumerate(user_ids):
            try:
                # Fetch user profile
                user_profile = await fetch_user_profile(user_id)
                
                # Generate embeddings
                embeddings = await embedding_generator.generate_user_embeddings(user_profile)
                
                # Save to database
                await embedding_generator.save_embeddings_to_db(user_id, embeddings)
                
                successful += 1
                print(f"[{idx+1}/{total_users}] ✓ User {user_id}")
            
            except Exception as e:
                failed += 1
                failed_user_ids.append(user_id)
                print(f"[{idx+1}/{total_users}] ✗ User {user_id}: {str(e)}")
        
        print(f"\nBatch generation complete: {successful} successful, {failed} failed")
        
        return BatchGenerateResponse(
            total_users=total_users,
            successful=successful,
            failed=failed,
            failed_user_ids=failed_user_ids
        )
    
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Batch generation failed: {str(e)}"
        )

@router.get("/status/{user_id}")
async def get_embedding_status(user_id: int):
    """Check if user has embeddings and when they were last updated"""
    query = """
    SELECT 
        user_id,
        interest_embedding,
        embedding_version,
        created_at,
        updated_at
    FROM user_embeddings
    WHERE user_id = $1
    """
    
    row = await db.fetch_one(query, user_id)
    
    if not row:
        return {
            "user_id": user_id,
            "has_embeddings": False,
            "message": "No embeddings found for this user"
        }
    
    # ✅ FIX: Check if embedding is all zeros
    interest_embedding = row["interest_embedding"]
    
    if _is_zero_vector(interest_embedding):
        print(f"[EmbeddingStatus] User {user_id} has zero vector - no interests")
        return {
            "user_id": user_id,
            "has_embeddings": False,
            "embedding_version": row["embedding_version"],
            "created_at": row["created_at"],
            "updated_at": row["updated_at"],
            "message": "User has no interests selected"
        }
    
    return {
        "user_id": user_id,
        "has_embeddings": True,
        "embedding_version": row["embedding_version"],
        "created_at": row["created_at"],
        "updated_at": row["updated_at"]
    }