-- Migration 003: Create vector similarity indexes
-- Date: 2025-12-23
-- Description: IVFFlat indexes for fast cosine similarity search

-- Main index for interest matching
CREATE INDEX IF NOT EXISTS idx_interest_embedding ON user_embeddings 
USING ivfflat (interest_embedding vector_cosine_ops)
WITH (lists = 100);

-- Index for academic-only searches
CREATE INDEX IF NOT EXISTS idx_academic_embedding ON user_embeddings 
USING ivfflat (academic_embedding vector_cosine_ops)
WITH (lists = 50);

-- Index for activity-only searches
CREATE INDEX IF NOT EXISTS idx_activity_embedding ON user_embeddings 
USING ivfflat (activity_embedding vector_cosine_ops)
WITH (lists = 50);

-- Regular index on user_id for joins
CREATE INDEX IF NOT EXISTS idx_user_embeddings_user_id ON user_embeddings(user_id);

-- Index on updated_at for cache invalidation
CREATE INDEX IF NOT EXISTS idx_user_embeddings_updated_at ON user_embeddings(updated_at);