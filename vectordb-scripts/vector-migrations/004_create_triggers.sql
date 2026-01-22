-- Migration 004: Create triggers for auto-update
-- Date: 2025-12-23
-- Description: Auto-update timestamp when embeddings change

CREATE OR REPLACE FUNCTION update_user_embeddings_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_update_user_embeddings_timestamp ON user_embeddings;

CREATE TRIGGER trg_update_user_embeddings_timestamp
BEFORE UPDATE ON user_embeddings
FOR EACH ROW
EXECUTE FUNCTION update_user_embeddings_timestamp();