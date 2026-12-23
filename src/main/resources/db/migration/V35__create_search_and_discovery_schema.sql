-- ==============================================================================
-- CricAuction Schema Migration V35: Global Search & Player Discovery (Module 21)
-- Supports search history logging, trending searches, and search acceleration.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS user_search_history (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
    query VARCHAR(255) NOT NULL,
    search_type VARCHAR(50) DEFAULT 'ALL',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_user_search_history_user ON user_search_history(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS search_trending_queries (
    id BIGSERIAL PRIMARY KEY,
    query VARCHAR(255) NOT NULL UNIQUE,
    search_count INT NOT NULL DEFAULT 1,
    city VARCHAR(100) DEFAULT 'Surat',
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_search_trending_count ON search_trending_queries(search_count DESC);
