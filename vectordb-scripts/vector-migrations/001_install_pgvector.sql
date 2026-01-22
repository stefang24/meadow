-- Migration 001: Install pgvector extension
-- Date: 2025-12-23
-- Description: Enable vector similarity search in PostgreSQL

CREATE EXTENSION IF NOT EXISTS vector;

-- Verify installation
SELECT extname, extversion FROM pg_extension WHERE extname = 'vector';