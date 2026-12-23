-- ==============================================================================
-- CricAuction Schema Migration V17: Visual Match Analytics (Module 25)
-- Supports televised-style match statistics: Manhattan graphs, Worm graphs,
-- Wagon Wheel zone breakdowns, Pitch Map lengths/lines, Head-to-Head matchups,
-- Batter vs Bowler face-offs, and Real-Time Match MVP Rankings.
-- ==============================================================================

-- 1. Match MVP Points Table (API 179)
CREATE TABLE IF NOT EXISTS match_mvp_points (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    player_id VARCHAR(50) NOT NULL,
    player_name VARCHAR(100),
    batting_points DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    bowling_points DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    fielding_points DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    total_points DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    rank INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_mvp_player UNIQUE (match_id, player_id)
);

CREATE INDEX IF NOT EXISTS idx_match_mvp_match_rank ON match_mvp_points(match_id, rank);
CREATE INDEX IF NOT EXISTS idx_match_mvp_player ON match_mvp_points(player_id);

-- Additional indexing for High-Velocity Visual Analytics aggregations
CREATE INDEX IF NOT EXISTS idx_deliveries_h2h ON match_deliveries(striker_id, bowler_id);
CREATE INDEX IF NOT EXISTS idx_deliveries_over_runs ON match_deliveries(match_id, innings_number, over_number, total_runs);
