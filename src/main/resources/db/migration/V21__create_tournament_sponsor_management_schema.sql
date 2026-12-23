-- ==============================================================================
-- CricAuction Schema Migration V21: Tournament Sponsor Management ("Super Sponsor") (Module 29)
-- Supports digital sponsorship deck, tier listings (Title, Powered By, Associate),
-- brand asset management, high-throughput impression/click telemetry, and ROI analytics.
-- ==============================================================================

-- 1. Tournament Sponsors Table (APIs 200, 201, 202, 205)
CREATE TABLE IF NOT EXISTS tournament_sponsors (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    brand_name VARCHAR(150) NOT NULL,
    tier VARCHAR(50) NOT NULL DEFAULT 'TITLE_SPONSOR',
    website_url VARCHAR(255),
    placement_slots_json TEXT NOT NULL DEFAULT '[]',
    logo_url VARCHAR(255),
    banner_url VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    total_impressions BIGINT NOT NULL DEFAULT 0,
    total_clicks BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_tournament_sponsors_tourn ON tournament_sponsors(tournament_id, is_active);

-- 2. Sponsor Impressions & Clicks Telemetry Table (APIs 203 & 204)
CREATE TABLE IF NOT EXISTS sponsor_impressions (
    id BIGSERIAL PRIMARY KEY,
    sponsor_id BIGINT NOT NULL REFERENCES tournament_sponsors(id) ON DELETE CASCADE,
    event_type VARCHAR(20) NOT NULL DEFAULT 'IMPRESSION',
    placement VARCHAR(50) NOT NULL DEFAULT 'SCORECARD_HEADER',
    match_id VARCHAR(50),
    user_id BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sponsor_impressions_sponsor ON sponsor_impressions(sponsor_id, event_type);
