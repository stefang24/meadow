-- Migration 002: Create user_embeddings table
-- Date: 2025-12-23
-- Description: Table for storing user vector embeddings

CREATE TABLE IF NOT EXISTS user_embeddings (
    user_id INT PRIMARY KEY,
    interest_embedding vector(128),      -- Main matching vector
    academic_embedding vector(64),       -- Academic interests only
    activity_embedding vector(64),       -- Activity types only
    behavior_embedding vector(128),      -- Future: meeting history
    embedding_version VARCHAR(20) NOT NULL DEFAULT 'v1.0',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_user FOREIGN KEY (user_id) 
        REFERENCES "Users"("Id") ON DELETE CASCADE
);

COMMENT ON TABLE user_embeddings IS 'Vector embeddings for recommendation system';
COMMENT ON COLUMN user_embeddings.interest_embedding IS 'Combined academic + activity interests (128-dim)';
COMMENT ON COLUMN user_embeddings.academic_embedding IS 'Academic interests only (64-dim)';
COMMENT ON COLUMN user_embeddings.activity_embedding IS 'Activity types only (64-dim)';
COMMENT ON COLUMN user_embeddings.behavior_embedding IS 'Future: meeting history patterns (128-dim)';