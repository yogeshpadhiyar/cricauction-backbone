-- ==============================================================================
-- CricAuction Schema Migration V33: Live Match Streaming System (Module 18)
-- Supports RTMP/HLS live video stream generation, viewer counts, VOD replays, and status transitions.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS match_live_streams (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    initiator_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    stream_type VARCHAR(50) NOT NULL DEFAULT 'IN_APP',
    title VARCHAR(255) NOT NULL,
    stream_key VARCHAR(100) NOT NULL,
    rtmp_url VARCHAR(500) NOT NULL,
    hls_url VARCHAR(500) NOT NULL,
    viewer_url VARCHAR(500) NOT NULL,
    vod_url VARCHAR(500),
    thumbnail_url VARCHAR(500),
    city VARCHAR(100) DEFAULT 'Surat',
    status VARCHAR(30) NOT NULL DEFAULT 'LIVE',
    viewer_count INT NOT NULL DEFAULT 0,
    peak_viewers INT NOT NULL DEFAULT 0,
    total_viewers INT NOT NULL DEFAULT 0,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_live_streams_match ON match_live_streams(match_id);
CREATE INDEX IF NOT EXISTS idx_match_live_streams_status ON match_live_streams(status);
CREATE INDEX IF NOT EXISTS idx_match_live_streams_city ON match_live_streams(city);
CREATE INDEX IF NOT EXISTS idx_match_live_streams_started ON match_live_streams(started_at DESC);
