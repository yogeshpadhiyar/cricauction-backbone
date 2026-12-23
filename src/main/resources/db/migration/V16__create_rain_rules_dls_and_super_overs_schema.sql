-- ==============================================================================
-- CricAuction Schema Migration V16: Rain Rules, DLS Method & Super Overs (Module 24)
-- Supports weather interruptions (rain delays), Duckworth-Lewis-Stern (DLS)
-- target recalculation, live par-score ticker, and independent Super Over eliminators.
-- ==============================================================================

-- 1. Match Weather Interruptions Table (API 166)
CREATE TABLE IF NOT EXISTS match_interruptions (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_number INT NOT NULL DEFAULT 1,
    interrupted_at_over DOUBLE PRECISION NOT NULL,
    reason VARCHAR(50) NOT NULL DEFAULT 'RAIN',
    interrupted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resumed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_interruptions_match ON match_interruptions(match_id, innings_number);

-- 2. Match DLS State Table (APIs 167 & 168)
CREATE TABLE IF NOT EXISTS match_dls_state (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE UNIQUE,
    method VARCHAR(50) NOT NULL DEFAULT 'DLS_V5_STANDARD',
    interrupted_at_over DOUBLE PRECISION,
    wickets_lost_at_stoppage INT NOT NULL DEFAULT 0,
    original_overs INT NOT NULL DEFAULT 20,
    revised_overs INT NOT NULL DEFAULT 20,
    team1_total_runs INT NOT NULL DEFAULT 0,
    team1_resources_used_percent DOUBLE PRECISION NOT NULL DEFAULT 100.0,
    team2_resources_available_percent DOUBLE PRECISION NOT NULL DEFAULT 100.0,
    revised_target_runs INT NOT NULL DEFAULT 0,
    overs_remaining DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    par_score_at_restart INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_dls_state_match ON match_dls_state(match_id);

-- 3. Super Over Innings Table (APIs 169 & 171)
CREATE TABLE IF NOT EXISTS super_over_innings (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    super_over_number INT NOT NULL DEFAULT 1,
    batting_first_team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    bowling_first_team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    current_innings INT NOT NULL DEFAULT 1,
    team1_runs INT NOT NULL DEFAULT 0,
    team1_wickets INT NOT NULL DEFAULT 0,
    team1_balls INT NOT NULL DEFAULT 0,
    team2_runs INT NOT NULL DEFAULT 0,
    team2_wickets INT NOT NULL DEFAULT 0,
    team2_balls INT NOT NULL DEFAULT 0,
    target_for_team2 INT,
    winner_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    result_description VARCHAR(255),
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_super_over_match ON super_over_innings(match_id, super_over_number);

-- 4. Super Over Deliveries Table (API 170)
CREATE TABLE IF NOT EXISTS super_over_deliveries (
    id BIGSERIAL PRIMARY KEY,
    super_over_id BIGINT NOT NULL REFERENCES super_over_innings(id) ON DELETE CASCADE,
    innings_number INT NOT NULL DEFAULT 1,
    ball_number INT NOT NULL,
    bowler_id VARCHAR(50) NOT NULL,
    striker_id VARCHAR(50) NOT NULL,
    non_striker_id VARCHAR(50) NOT NULL,
    runs_off_bat INT NOT NULL DEFAULT 0,
    extra_type VARCHAR(20),
    extra_runs INT NOT NULL DEFAULT 0,
    total_runs INT NOT NULL DEFAULT 0,
    is_wicket BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_super_over_deliveries ON super_over_deliveries(super_over_id, innings_number);
