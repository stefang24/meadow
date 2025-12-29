from pydantic import BaseModel, Field
from typing import List, Optional
from datetime import datetime

# Interest Models
class Interest(BaseModel):
    id: int
    name: str
    category: str  # "Akademska" or "Aktivnost"

# User Profile Model
class UserProfile(BaseModel):
    id: int
    first_name: str = Field(alias="firstName")
    last_name: str = Field(alias="lastName")
    city: str
    gender: str
    study_level: str = Field(alias="studyLevel")
    study_program_name: str = Field(alias="studyProgramName")
    faculty_name: str = Field(alias="facultyName")
    university_name: str = Field(alias="universityName")
    interests: List[Interest]
    
    class Config:
        populate_by_name = True

# Embedding Generation Models
class GenerateEmbeddingRequest(BaseModel):
    user_id: int

class GenerateEmbeddingResponse(BaseModel):
    user_id: int
    success: bool
    message: str
    embedding_version: str
    created_at: Optional[datetime] = None

class BatchGenerateRequest(BaseModel):
    user_ids: Optional[List[int]] = None  # If None, generate for all users

class BatchGenerateResponse(BaseModel):
    total_users: int
    successful: int
    failed: int
    failed_user_ids: List[int]

# Recommendation Models
class RecommendationFilters(BaseModel):
    city: Optional[str] = None
    faculty: Optional[str] = None
    gender: Optional[str] = None
    study_level: Optional[str] = None
    min_study_year: Optional[int] = None
    max_study_year: Optional[int] = None

class RecommendUsersRequest(BaseModel):
    user_id: int
    filters: Optional[RecommendationFilters] = None
    limit: int = Field(default=20, le=50)

class RecommendedUser(BaseModel):
    id: int
    first_name: str
    last_name: str
    city: str
    gender: str
    study_level: str
    study_program_name: str
    faculty_name: str
    university_name: str
    interests: List[Interest]
    similarity_score: float
    final_score: float
    match_reasons: List[str]

class RecommendUsersResponse(BaseModel):
    user_id: int
    recommendations: List[RecommendedUser]
    total_found: int