import numpy as np
from sentence_transformers import SentenceTransformer
from sklearn.preprocessing import normalize
from typing import List, Tuple, Optional
from app.config import settings
from app.models.schemas import Interest, UserProfile
from app.database import db

class EmbeddingGenerator:
    def __init__(self):
        print(f"Loading embedding model: {settings.embedding_model_name}")
        self.model = SentenceTransformer(settings.embedding_model_name)
        self.model_dim = self.model.get_sentence_embedding_dimension()
        print(f"✓ Model loaded. Dimension: {self.model_dim}")
        
        # Cache for interest embeddings (avoid recomputing)
        self.interest_cache = {}
    
    def _get_semantic_embedding(self, text: str) -> np.ndarray:
        """Generate semantic embedding for text"""
        if text in self.interest_cache:
            return self.interest_cache[text]
        
        embedding = self.model.encode(text, convert_to_numpy=True)
        self.interest_cache[text] = embedding
        return embedding
    
    def _get_categorical_embedding(self, interests: List[Interest], 
                                   all_interests: List[str]) -> np.ndarray:
        """One-hot encoding for exact interest matching"""
        embedding = np.zeros(len(all_interests))
        interest_names = [i.name for i in interests]
        
        for idx, interest_name in enumerate(all_interests):
            if interest_name in interest_names:
                embedding[idx] = 1.0
        
        return embedding
    
    def _combine_embeddings(self, semantic: np.ndarray, 
                        categorical: np.ndarray) -> np.ndarray:
        """Combine semantic and categorical embeddings with weights"""
        # Pad categorical to match semantic dimension
        if len(categorical) < len(semantic):
            padding = np.zeros(len(semantic) - len(categorical))
            categorical = np.concatenate([categorical, padding])
        elif len(categorical) > len(semantic):
            categorical = categorical[:len(semantic)]
        
        # Normalize both
        semantic_norm = normalize(semantic.reshape(1, -1))[0]
        categorical_norm = normalize(categorical.reshape(1, -1))[0]
        
        # Weighted combination
        combined = (
            settings.semantic_weight * semantic_norm + 
            settings.categorical_weight * categorical_norm
        )
        
        return normalize(combined.reshape(1, -1))[0]
    
    def _pad_or_truncate(self, embedding: np.ndarray, target_dim: int) -> np.ndarray:
        """Ensure embedding has exact target dimension"""
        current_dim = len(embedding)
        
        if current_dim == target_dim:
            return embedding
        elif current_dim < target_dim:
            # Pad with zeros
            padding = np.zeros(target_dim - current_dim)
            return np.concatenate([embedding, padding])
        else:
            # Truncate
            return embedding[:target_dim]
    
    async def generate_user_embeddings(self, user_profile: UserProfile) -> dict:
        """
        Generate all embeddings for a user
        Returns: dict with interest_embedding, academic_embedding, activity_embedding
        """
        # Fetch all possible interests from database for categorical encoding
        all_interests_query = 'SELECT "Name" FROM "Interests" ORDER BY "Name"'
        all_interests_rows = await db.fetch_all(all_interests_query)
        all_interests = [row['Name'] for row in all_interests_rows]
        
        # Separate academic and activity interests
        academic_interests = [i for i in user_profile.interests if i.category == "Akademska"]
        activity_interests = [i for i in user_profile.interests if i.category == "Aktivnost"]
        
        # 1. Generate INTEREST EMBEDDING (combined academic + activity)
        if user_profile.interests:
            # Semantic: encode all interest names
            interest_texts = [i.name for i in user_profile.interests]
            semantic_embeddings = [self._get_semantic_embedding(text) for text in interest_texts]
            semantic_combined = np.mean(semantic_embeddings, axis=0)
            
            # Categorical: one-hot for all interests
            categorical = self._get_categorical_embedding(user_profile.interests, all_interests)
            
            # Combine and resize to 128-dim
            interest_embedding = self._combine_embeddings(semantic_combined, categorical)
            interest_embedding = self._pad_or_truncate(interest_embedding, settings.interest_embedding_dim)
        else:
            # No interests: zero vector
            interest_embedding = np.zeros(settings.interest_embedding_dim)
        
        # 2. Generate ACADEMIC EMBEDDING (64-dim)
        if academic_interests:
            academic_texts = [i.name for i in academic_interests]
            academic_semantic = [self._get_semantic_embedding(text) for text in academic_texts]
            academic_combined = np.mean(academic_semantic, axis=0)
            
            academic_categorical = self._get_categorical_embedding(academic_interests, all_interests)
            academic_embedding = self._combine_embeddings(academic_combined, academic_categorical)
            academic_embedding = self._pad_or_truncate(academic_embedding, settings.academic_embedding_dim)
        else:
            academic_embedding = np.zeros(settings.academic_embedding_dim)
        
        # 3. Generate ACTIVITY EMBEDDING (64-dim)
        if activity_interests:
            activity_texts = [i.name for i in activity_interests]
            activity_semantic = [self._get_semantic_embedding(text) for text in activity_texts]
            activity_combined = np.mean(activity_semantic, axis=0)
            
            activity_categorical = self._get_categorical_embedding(activity_interests, all_interests)
            activity_embedding = self._combine_embeddings(activity_combined, activity_categorical)
            activity_embedding = self._pad_or_truncate(activity_embedding, settings.activity_embedding_dim)
        else:
            activity_embedding = np.zeros(settings.activity_embedding_dim)
        
        # 4. BEHAVIOR EMBEDDING (future, currently NULL)
        behavior_embedding = None
        
        return {
            "interest_embedding": interest_embedding.tolist(),
            "academic_embedding": academic_embedding.tolist(),
            "activity_embedding": activity_embedding.tolist(),
            "behavior_embedding": behavior_embedding
        }
    
    async def save_embeddings_to_db(self, user_id: int, embeddings: dict):
        """Save or update embeddings in database"""
        query = """
        INSERT INTO user_embeddings (
            user_id, 
            interest_embedding, 
            academic_embedding, 
            activity_embedding,
            behavior_embedding,
            embedding_version,
            created_at,
            updated_at
        ) VALUES ($1, $2::vector, $3::vector, $4::vector, $5::vector, $6, NOW(), NOW())
        ON CONFLICT (user_id) 
        DO UPDATE SET
            interest_embedding = EXCLUDED.interest_embedding,
            academic_embedding = EXCLUDED.academic_embedding,
            activity_embedding = EXCLUDED.activity_embedding,
            behavior_embedding = EXCLUDED.behavior_embedding,
            embedding_version = EXCLUDED.embedding_version,
            updated_at = NOW()
        """
        
        await db.execute(
            query,
            user_id,
            str(embeddings["interest_embedding"]),
            str(embeddings["academic_embedding"]),
            str(embeddings["activity_embedding"]),
            None if embeddings["behavior_embedding"] is None else str(embeddings["behavior_embedding"]),
            settings.embedding_version
        )

# Global instance
embedding_generator = EmbeddingGenerator()