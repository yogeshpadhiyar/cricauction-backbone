-- ==============================================================================
-- CricAuction Schema Migration V29: Community Classifieds System (Module 14)
-- Supports community board posts, responses/interest expressions, post boosting,
-- spam reporting, location-based discovery, and admin dashboard statistics.
-- ==============================================================================

-- 1. Community Classifieds Posts Table (APIs 92, 93, 94, 96, 98, 99, 102, 103)
CREATE TABLE IF NOT EXISTS classifieds_posts (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    post_type VARCHAR(50) NOT NULL DEFAULT 'PLAYER_LOOKING_FOR_TEAM',
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    city VARCHAR(100) NOT NULL DEFAULT 'Surat',
    state VARCHAR(100) DEFAULT 'Gujarat',
    format VARCHAR(20) DEFAULT 'T20',
    player_role VARCHAR(50),
    availability VARCHAR(100),
    contact_preference VARCHAR(50) DEFAULT 'IN_APP',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    responses_count INT NOT NULL DEFAULT 0,
    is_featured BOOLEAN NOT NULL DEFAULT FALSE,
    boosted_until DATE,
    expires_at DATE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_classifieds_user ON classifieds_posts(user_id);
CREATE INDEX IF NOT EXISTS idx_classifieds_type ON classifieds_posts(post_type);
CREATE INDEX IF NOT EXISTS idx_classifieds_city ON classifieds_posts(city);
CREATE INDEX IF NOT EXISTS idx_classifieds_status ON classifieds_posts(status);
CREATE INDEX IF NOT EXISTS idx_classifieds_featured ON classifieds_posts(is_featured);

-- 2. Classifieds Responses Table (APIs 95 & 97)
CREATE TABLE IF NOT EXISTS classifieds_responses (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    post_id BIGINT NOT NULL REFERENCES classifieds_posts(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_classifieds_responses_post ON classifieds_responses(post_id);
CREATE INDEX IF NOT EXISTS idx_classifieds_responses_user ON classifieds_responses(user_id);

-- 3. Classifieds Abuse Reports Table (API 100)
CREATE TABLE IF NOT EXISTS classifieds_reports (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL REFERENCES classifieds_posts(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_classifieds_reports_post ON classifieds_reports(post_id);
