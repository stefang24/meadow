import os
from pydantic_settings import BaseSettings

class Settings(BaseSettings):
    # Database
    database_url: str = os.getenv(
        "DATABASE_URL", 
        "postgresql://postgres:postgres@localhost:5433/meadow"
    )
    
    # Embedding Model
    embedding_model_name: str = "sentence-transformers/all-MiniLM-L6-v2"
    
    # Vector Dimensions
    interest_embedding_dim: int = 128
    academic_embedding_dim: int = 64
    activity_embedding_dim: int = 64
    behavior_embedding_dim: int = 128
    
    # Embedding Weights (for combining semantic + categorical)
    semantic_weight: float = 0.7
    categorical_weight: float = 0.3
    
    # Recommendation Scoring Weights
    vector_similarity_weight: float = 0.7
    business_rules_weight: float = 0.3
    
    # Business Rule Boosts
    same_city_boost: float = 0.4
    same_faculty_boost: float = 0.3
    study_level_proximity_boost: float = 0.2
    same_university_boost: float = 0.1
    
    # Recommendation Limits
    max_recommendations: int = 20
    
    # Embedding Version
    embedding_version: str = "v1.0"
    
    class Config:
        env_file = ".env"
        case_sensitive = False

settings = Settings()