-- ==============================================================================
-- CricAuction Schema Migration V15: Professional Ball-by-Ball Scoring Engine (Module 23)
-- High-frequency delivery logging, spatial coordinates, player match stats fast state,
-- partnerships, dismissal details, commentary ledger, and undo support.
-- ==============================================================================

-- 1. Match Deliveries Table (API 156, 157, 158, 159)
CREATE TABLE IF NOT EXISTS match_deliveries (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_number INT NOT NULL DEFAULT 1,
    over_number INT NOT NULL,
    ball_number_in_over INT NOT NULL,
    legal_ball_number INT NOT NULL DEFAULT 0,
    bowler_id VARCHAR(50) NOT NULL,
    striker_id VARCHAR(50) NOT NULL,
    non_striker_id VARCHAR(50) NOT NULL,
    runs_off_bat INT NOT NULL DEFAULT 0,
    extra_type VARCHAR(20),
    extra_runs INT NOT NULL DEFAULT 0,
    total_runs INT NOT NULL DEFAULT 0,
    is_boundary BOOLEAN NOT NULL DEFAULT FALSE,
    boundary_type VARCHAR(10),
    is_wicket BOOLEAN NOT NULL DEFAULT FALSE,
    dismissal_type VARCHAR(30),
    dismissed_player_id VARCHAR(50),
    dismissed_role VARCHAR(20),
    primary_fielder_id VARCHAR(50),
    secondary_fielder_id VARCHAR(50),
    is_direct_hit BOOLEAN DEFAULT FALSE,
    ball_speed_kmph DOUBLE PRECISION,
    is_free_hit BOOLEAN NOT NULL DEFAULT FALSE,
    is_undone BOOLEAN NOT NULL DEFAULT FALSE,
    commentary_text TEXT,
    is_milestone BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_deliveries_match_innings ON match_deliveries(match_id, innings_number, id DESC);
CREATE INDEX IF NOT EXISTS idx_match_deliveries_over ON match_deliveries(match_id, innings_number, over_number);
CREATE INDEX IF NOT EXISTS idx_match_deliveries_striker ON match_deliveries(striker_id);
CREATE INDEX IF NOT EXISTS idx_match_deliveries_bowler ON match_deliveries(bowler_id);

-- 2. Delivery Spatial Coordinates Table (Wagon Wheel & Pitch Map)
CREATE TABLE IF NOT EXISTS delivery_coordinates (
    id BIGSERIAL PRIMARY KEY,
    delivery_id BIGINT NOT NULL REFERENCES match_deliveries(id) ON DELETE CASCADE UNIQUE,
    wagon_wheel_angle_degrees DOUBLE PRECISION,
    wagon_wheel_zone VARCHAR(30),
    wagon_wheel_distance_meters DOUBLE PRECISION,
    pitch_map_x DOUBLE PRECISION,
    pitch_map_y DOUBLE PRECISION,
    pitch_length VARCHAR(30),
    pitch_line VARCHAR(30),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_delivery_coordinates_delivery ON delivery_coordinates(delivery_id);

-- 3. Match Player Stats Fast State Table (O(1) lookups for player live figures)
CREATE TABLE IF NOT EXISTS match_player_stats (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_number INT NOT NULL DEFAULT 1,
    player_id VARCHAR(50) NOT NULL,
    player_name VARCHAR(100),
    team_id BIGINT REFERENCES teams(id) ON DELETE CASCADE,
    batting_runs INT NOT NULL DEFAULT 0,
    balls_faced INT NOT NULL DEFAULT 0,
    fours INT NOT NULL DEFAULT 0,
    sixes INT NOT NULL DEFAULT 0,
    is_out BOOLEAN NOT NULL DEFAULT FALSE,
    dismissal_summary VARCHAR(255),
    overs_bowled INT NOT NULL DEFAULT 0,
    balls_bowled_in_current_over INT NOT NULL DEFAULT 0,
    maiden_overs INT NOT NULL DEFAULT 0,
    runs_conceded INT NOT NULL DEFAULT 0,
    wickets_taken INT NOT NULL DEFAULT 0,
    dots_bowled INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_player_match_innings UNIQUE (match_id, innings_number, player_id)
);

CREATE INDEX IF NOT EXISTS idx_match_player_stats_match ON match_player_stats(match_id, innings_number);
CREATE INDEX IF NOT EXISTS idx_match_player_stats_player ON match_player_stats(player_id);

-- 4. Match Partnerships Table
CREATE TABLE IF NOT EXISTS match_partnerships (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_number INT NOT NULL DEFAULT 1,
    wicket_number INT NOT NULL,
    batsman1_id VARCHAR(50) NOT NULL,
    batsman2_id VARCHAR(50) NOT NULL,
    runs INT NOT NULL DEFAULT 0,
    balls INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_partnerships_active ON match_partnerships(match_id, innings_number, is_active);
