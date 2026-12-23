-- ==============================================================================
-- CricAuction Schema Migration V14: Match Setup, Toss & Playing XI Lineups (Module 22)
-- Supports virtual coin toss, bat/bowl decisions, pitch/weather conditions,
-- team Playing XI and bench substitutes locking, guest players, match rules,
-- innings initialization, and in-game player substitutions.
-- ==============================================================================

-- 1. Match Rules Table (API 152)
CREATE TABLE IF NOT EXISTS match_rules (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    total_overs INT NOT NULL DEFAULT 20,
    max_overs_per_bowler INT NOT NULL DEFAULT 4,
    ball_type VARCHAR(30) NOT NULL DEFAULT 'LEATHER',
    powerplay_overs_json TEXT NOT NULL DEFAULT '[]',
    wide_penalty_runs INT NOT NULL DEFAULT 1,
    no_ball_penalty_runs INT NOT NULL DEFAULT 1,
    free_hit_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    dls_applicable BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_rules_match UNIQUE (match_id)
);

CREATE INDEX IF NOT EXISTS idx_match_rules_match ON match_rules(match_id);

-- 2. Match Toss & Conditions Table (APIs 150 & 151)
CREATE TABLE IF NOT EXISTS match_toss (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    calling_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    toss_call VARCHAR(10),
    toss_outcome VARCHAR(10),
    winner_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    elected_to VARCHAR(10),
    pitch_condition VARCHAR(50),
    weather_condition VARCHAR(50),
    ground_condition VARCHAR(50),
    toss_summary VARCHAR(255),
    flipped_at TIMESTAMP WITH TIME ZONE,
    decided_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_toss_match UNIQUE (match_id)
);

CREATE INDEX IF NOT EXISTS idx_match_toss_match ON match_toss(match_id);

-- 3. Match Lineups Table (API 148)
CREATE TABLE IF NOT EXISTS match_lineups (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    captain_player_id VARCHAR(50) NOT NULL,
    vice_captain_player_id VARCHAR(50),
    wicket_keeper_player_id VARCHAR(50),
    playing_xi_json TEXT NOT NULL DEFAULT '[]',
    substitutes_json TEXT NOT NULL DEFAULT '[]',
    impact_nominees_json TEXT NOT NULL DEFAULT '[]',
    is_locked BOOLEAN NOT NULL DEFAULT TRUE,
    locked_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_team_lineup UNIQUE (match_id, team_id)
);

CREATE INDEX IF NOT EXISTS idx_match_lineups_match_team ON match_lineups(match_id, team_id);
CREATE INDEX IF NOT EXISTS idx_match_lineups_team ON match_lineups(team_id);

-- 4. Match Guest Players Table (API 149)
CREATE TABLE IF NOT EXISTS match_guest_players (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    guest_id VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    mobile VARCHAR(20),
    playing_role VARCHAR(50) NOT NULL DEFAULT 'All-Rounder',
    batting_style VARCHAR(50),
    bowling_style VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_guest_players_match_team ON match_guest_players(match_id, team_id);
CREATE INDEX IF NOT EXISTS idx_match_guest_players_guest_id ON match_guest_players(guest_id);

-- 5. Match Substitutions Audit Table (API 154)
CREATE TABLE IF NOT EXISTS match_substitutions (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    outgoing_player_id VARCHAR(50) NOT NULL,
    incoming_player_id VARCHAR(50) NOT NULL,
    reason VARCHAR(50) NOT NULL,
    over_number INT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_subs_match_team ON match_substitutions(match_id, team_id);

-- 6. Match Scorecards non-striker and batting/bowling team extensions (API 153)
ALTER TABLE match_scorecards ADD COLUMN IF NOT EXISTS non_striker_id VARCHAR(50);
ALTER TABLE match_scorecards ADD COLUMN IF NOT EXISTS non_striker_name VARCHAR(100);
ALTER TABLE match_scorecards ADD COLUMN IF NOT EXISTS batting_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL;
ALTER TABLE match_scorecards ADD COLUMN IF NOT EXISTS bowling_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL;
