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
    user_id: int = Field(alias="userId")
    
    class Config:
        populate_by_name = True

class GenerateEmbeddingResponse(BaseModel):
    user_id: int = Field(alias="userId")
    success: bool
    message: str
    embedding_version: str
    created_at: Optional[datetime] = Field(None, alias="createdAt")
    
    class Config:
        populate_by_name = True

class BatchGenerateRequest(BaseModel):
    user_ids: Optional[List[int]] = Field(None, alias="userIds")
    
    class Config:
        populate_by_name = True

class BatchGenerateResponse(BaseModel):
    total_users: int = Field(alias="totalUsers")
    successful: int
    failed: int
    failed_user_ids: List[int] = Field(alias="failedUserIds")
    
    class Config:
        populate_by_name = True

# Recommendation Models
class RecommendationFilters(BaseModel):
    city: Optional[str] = None
    faculty: Optional[str] = None
    gender: Optional[str] = None
    study_level: Optional[str] = Field(None, alias="studyLevel")
    min_study_year: Optional[int] = Field(None, alias="minStudyYear")
    max_study_year: Optional[int] = Field(None, alias="maxStudyYear")
    
    class Config:
        populate_by_name = True

class RecommendUsersRequest(BaseModel):
    user_id: int = Field(alias="userId")
    filters: Optional[RecommendationFilters] = None
    limit: int = Field(default=20, le=50)
    
    class Config:
        populate_by_name = True

class RecommendedUser(BaseModel):
    id: int
    first_name: str = Field(alias="firstName")
    last_name: str = Field(alias="lastName")
    city: str
    gender: str
    study_level: str = Field(alias="studyLevel")
    study_program_name: str = Field(alias="studyProgramName")
    faculty_name: str = Field(alias="facultyName")
    university_name: str = Field(alias="universityName")
    picture: Optional[str] = None  # ADD THIS
    interests: List[Interest]
    similarity_score: float = Field(alias="similarityScore")
    final_score: float = Field(alias="finalScore")
    match_reasons: List[str] = Field(alias="matchReasons")
    
    class Config:
        populate_by_name = True

class RecommendUsersResponse(BaseModel):
    user_id: int = Field(alias="userId")
    recommendations: List[RecommendedUser]
    total_found: int = Field(alias="totalFound")
    
    class Config:
        populate_by_name = True