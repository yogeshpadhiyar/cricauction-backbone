-- ==============================================================================
-- CricAuction Schema Migration V24: White-Label App & Broadcast Overlays (Module 32)
-- Supports custom white-label branding, custom subdomains, OBS/vMix live streaming
-- browser source graphics, embeddable web widgets, graphic event triggers, and PDF exports.
-- ==============================================================================

-- 1. White-Label Tournament App Branding Table (API 218)
CREATE TABLE IF NOT EXISTS white_label_configs (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE UNIQUE,
    app_name VARCHAR(150) NOT NULL,
    primary_color_hex VARCHAR(20) NOT NULL DEFAULT '#1E3A8A',
    accent_color_hex VARCHAR(20) NOT NULL DEFAULT '#F59E0B',
    custom_domain VARCHAR(150),
    portal_url VARCHAR(255),
    exclusive_sponsor_only BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_white_label_tourn ON white_label_configs(tournament_id);

-- 2. Broadcast Stream Overlays & Graphic Triggers Table (APIs 219 & 221)
CREATE TABLE IF NOT EXISTS broadcast_overlay_tokens (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE UNIQUE,
    overlay_token VARCHAR(100) NOT NULL,
    last_triggered_graphic VARCHAR(50),
    sponsor_logo_url VARCHAR(255),
    graphic_duration_seconds INT DEFAULT 5,
    triggered_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_broadcast_tokens_match ON broadcast_overlay_tokens(match_id);
