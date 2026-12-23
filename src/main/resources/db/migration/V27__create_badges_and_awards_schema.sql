-- ==============================================================================
-- CricAuction Schema Migration V27: Badges & Awards System (Module 12)
-- Supports badge definitions catalog, user earned badges, profile badge showcase,
-- event-driven evaluation, and leaderboard-based awards recognition.
-- ==============================================================================

-- 1. Badges Definition Catalog Table (API 81)
CREATE TABLE IF NOT EXISTS badges (
    id BIGSERIAL PRIMARY KEY,
    badge_id VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    category VARCHAR(30) NOT NULL,
    icon VARCHAR(255) NOT NULL,
    rarity VARCHAR(20) NOT NULL DEFAULT 'COMMON',
    earned_count INT NOT NULL DEFAULT 0,
    criteria_json TEXT DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_badges_category ON badges(category);

-- Seed standard badge catalog
INSERT INTO badges (badge_id, name, description, category, icon, rarity, earned_count)
VALUES
('badge_century_king', 'Century King', 'Score 100+ runs in a single innings.', 'batting', 'https://cdn.cricauction.app/badges/century_king.png', 'RARE', 142),
('badge_hat_trick', 'Hat-Trick Hero', 'Take 3 wickets in 3 consecutive balls.', 'bowling', 'https://cdn.cricauction.app/badges/hat_trick.png', 'EPIC', 28),
('badge_auction_star', 'Auction Star', 'Sold for 5x or more your base price at auction.', 'auction', 'https://cdn.cricauction.app/badges/auction_star.png', 'UNCOMMON', 384),
('badge_iron_man', 'Iron Man', 'Play 50+ matches on the platform.', 'tournament', 'https://cdn.cricauction.app/badges/iron_man.png', 'COMMON', 910),
('badge_top_scorer', 'Top Scorer', 'Highest run scorer in a tournament.', 'batting', 'https://cdn.cricauction.app/badges/top_scorer.png', 'RARE', 75)
ON CONFLICT (badge_id) DO NOTHING;

-- 2. User Earned Badges Table (APIs 82, 83, 85)
CREATE TABLE IF NOT EXISTS user_badges (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    badge_id VARCHAR(50) NOT NULL REFERENCES badges(badge_id) ON DELETE CASCADE,
    trigger_context VARCHAR(255),
    is_showcased BOOLEAN NOT NULL DEFAULT FALSE,
    earned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_badge UNIQUE (user_id, badge_id)
);

CREATE INDEX IF NOT EXISTS idx_user_badges_user ON user_badges(user_id);
CREATE INDEX IF NOT EXISTS idx_user_badges_badge ON user_badges(badge_id);

-- 3. User Badge Showcase Table (API 84)
CREATE TABLE IF NOT EXISTS badge_showcase (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    badge_id VARCHAR(50) NOT NULL REFERENCES badges(badge_id) ON DELETE CASCADE,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_showcase_badge UNIQUE (user_id, badge_id)
);

CREATE INDEX IF NOT EXISTS idx_badge_showcase_user ON badge_showcase(user_id);
