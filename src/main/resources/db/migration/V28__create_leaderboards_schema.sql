-- ==============================================================================
-- CricAuction Schema Migration V28: Leaderboards System (Module 13)
-- Supports geographic ranking of players and teams across Batting, Bowling, MVP,
-- Team performance, and Top Auction Sold Prices across City, State, and National tiers.
-- ==============================================================================

-- 1. Leaderboard Snapshots Table (APIs 87, 88, 89, 90, 91)
CREATE TABLE IF NOT EXISTS leaderboard_snapshots (
    id BIGSERIAL PRIMARY KEY,
    snapshot_type VARCHAR(50) NOT NULL,
    scope VARCHAR(20) NOT NULL DEFAULT 'CITY',
    scope_value VARCHAR(100) NOT NULL DEFAULT 'Surat',
    period VARCHAR(20) NOT NULL DEFAULT 'THISMONTH',
    format VARCHAR(20) NOT NULL DEFAULT 'T20',
    data_json TEXT NOT NULL DEFAULT '[]',
    total_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_leaderboard_snapshot UNIQUE (snapshot_type, scope, scope_value, period, format)
);

CREATE INDEX IF NOT EXISTS idx_leaderboard_lookup ON leaderboard_snapshots(snapshot_type, scope, scope_value);
