-- ==============================================================================
-- CricAuction Schema Migration V25: Social Follow System & Activity Feed (Module 10)
-- Supports user social graph (follow/unfollow, followers, following), activity feed,
-- cheers (likes), comments, and public social profile summaries.
-- ==============================================================================

-- 1. User Social Follow Relationships Table (APIs 63, 64, 65, 66)
CREATE TABLE IF NOT EXISTS user_follows (
    id BIGSERIAL PRIMARY KEY,
    follower_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    following_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_follow UNIQUE (follower_id, following_id),
    CONSTRAINT chk_no_self_follow CHECK (follower_id <> following_id)
);

CREATE INDEX IF NOT EXISTS idx_user_follows_follower ON user_follows(follower_id);
CREATE INDEX IF NOT EXISTS idx_user_follows_following ON user_follows(following_id);

-- 2. Activity Feed Posts Table (API 67)
CREATE TABLE IF NOT EXISTS activity_feed (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_type VARCHAR(50) NOT NULL DEFAULT 'MATCH_PERFORMANCE',
    content_json TEXT NOT NULL DEFAULT '{}',
    cheers_count INT NOT NULL DEFAULT 0,
    comments_count INT NOT NULL DEFAULT 0,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_activity_feed_user ON activity_feed(user_id);
CREATE INDEX IF NOT EXISTS idx_activity_feed_type ON activity_feed(activity_type);
CREATE INDEX IF NOT EXISTS idx_activity_feed_created ON activity_feed(created_at DESC);

-- 3. Feed Cheers (Likes) Table (APIs 68 & 69)
CREATE TABLE IF NOT EXISTS feed_cheers (
    id BIGSERIAL PRIMARY KEY,
    feed_id BIGINT NOT NULL REFERENCES activity_feed(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_feed_user_cheer UNIQUE (feed_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_feed_cheers_feed ON feed_cheers(feed_id);
CREATE INDEX IF NOT EXISTS idx_feed_cheers_user ON feed_cheers(user_id);

-- 4. Feed Comments Table (APIs 70 & 71)
CREATE TABLE IF NOT EXISTS feed_comments (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    feed_id BIGINT NOT NULL REFERENCES activity_feed(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    comment_text TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_feed_comments_feed ON feed_comments(feed_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_feed_comments_user ON feed_comments(user_id);
