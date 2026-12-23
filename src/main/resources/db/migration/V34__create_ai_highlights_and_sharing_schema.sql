-- ==============================================================================
-- CricAuction Schema Migration V34: AI Highlights & Social Sharing System (Module 19)
-- Supports AI highlight clip jobs, social share cards, tournament reels, and WhatsApp deep links.
-- ==============================================================================

-- 1. Match AI Highlights Table (APIs 134, 135, 136, 138)
CREATE TABLE IF NOT EXISTS match_ai_highlights (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    tournament_id BIGINT REFERENCES tournaments(id) ON DELETE CASCADE,
    player_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    thumbnail_url VARCHAR(500),
    share_card_url VARCHAR(500),
    share_link VARCHAR(500),
    video_clip_url VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_ai_highlights_match ON match_ai_highlights(match_id);
CREATE INDEX IF NOT EXISTS idx_match_ai_highlights_tournament ON match_ai_highlights(tournament_id);
CREATE INDEX IF NOT EXISTS idx_match_ai_highlights_player ON match_ai_highlights(player_user_id);

-- 2. Highlight Generation Jobs Table (API 134)
CREATE TABLE IF NOT EXISTS highlight_generation_jobs (
    id BIGSERIAL PRIMARY KEY,
    job_id VARCHAR(50) NOT NULL UNIQUE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    requested_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    types TEXT NOT NULL DEFAULT '["TOP_PERFORMANCES"]',
    status VARCHAR(30) NOT NULL DEFAULT 'PROCESSING',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_highlight_jobs_match ON highlight_generation_jobs(match_id);

-- 3. Player Match Share Cards Table (API 137)
CREATE TABLE IF NOT EXISTS player_match_share_cards (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    share_card_url VARCHAR(500) NOT NULL,
    deep_link VARCHAR(500) NOT NULL,
    runs INT DEFAULT 0,
    balls INT DEFAULT 0,
    wickets INT DEFAULT 0,
    overs NUMERIC(4,1) DEFAULT 0.0,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_player_match_share_card UNIQUE (user_id, match_id)
);

CREATE INDEX IF NOT EXISTS idx_player_match_share_cards_user ON player_match_share_cards(user_id);
CREATE INDEX IF NOT EXISTS idx_player_match_share_cards_match ON player_match_share_cards(match_id);
