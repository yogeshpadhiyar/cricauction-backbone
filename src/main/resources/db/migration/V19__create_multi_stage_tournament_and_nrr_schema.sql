-- ==============================================================================
-- CricAuction Schema Migration V19: Multi-Stage Tournament Formats & Advanced NRR (Module 27)
-- Supports multi-stage tournaments (Groups + IPL Playoffs, Super 8s, Double Elimination),
-- automated fixture generation, group standings with exact Net Run Rate (NRR),
-- playoff bracket tree tracking, qualification predictor, and custom tie-breaker priorities.
-- ==============================================================================

-- 1. Tournament Stages & Format Structure Table (API 187)
CREATE TABLE IF NOT EXISTS tournament_stages (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    format VARCHAR(50) NOT NULL DEFAULT 'GROUPS_AND_IPL_PLAYOFFS',
    groups_json TEXT NOT NULL DEFAULT '[]',
    progression_json TEXT NOT NULL DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tournament_stage UNIQUE (tournament_id)
);

CREATE INDEX IF NOT EXISTS idx_tournament_stages_tournament ON tournament_stages(tournament_id);

-- 2. Tournament Groups Table
CREATE TABLE IF NOT EXISTS tournament_groups (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    group_name VARCHAR(100) NOT NULL,
    team_ids_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tournament_group_name UNIQUE (tournament_id, group_name)
);

CREATE INDEX IF NOT EXISTS idx_tournament_groups_tourn ON tournament_groups(tournament_id);

-- 3. Group Standings & Advanced NRR Table (APIs 189 & 194)
CREATE TABLE IF NOT EXISTS tournament_group_standings (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    group_name VARCHAR(100) NOT NULL,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    team_name VARCHAR(150) NOT NULL,
    rank INT NOT NULL DEFAULT 1,
    played INT NOT NULL DEFAULT 0,
    won INT NOT NULL DEFAULT 0,
    lost INT NOT NULL DEFAULT 0,
    tied INT NOT NULL DEFAULT 0,
    nr INT NOT NULL DEFAULT 0,
    points INT NOT NULL DEFAULT 0,
    for_runs INT NOT NULL DEFAULT 0,
    for_balls INT NOT NULL DEFAULT 0,
    against_runs INT NOT NULL DEFAULT 0,
    against_balls INT NOT NULL DEFAULT 0,
    nrr DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    qualification_status VARCHAR(50) NOT NULL DEFAULT 'IN_CONTENTION',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_group_team_standing UNIQUE (tournament_id, group_name, team_id)
);

CREATE INDEX IF NOT EXISTS idx_group_standings_rank ON tournament_group_standings(tournament_id, group_name, rank);

-- 4. Tournament Playoff Bracket Tree Table (APIs 191 & 192)
CREATE TABLE IF NOT EXISTS tournament_playoffs (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    slot_name VARCHAR(50) NOT NULL,
    match_id BIGINT REFERENCES matches(id) ON DELETE SET NULL,
    team1_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    team2_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    winner_moves_to VARCHAR(50),
    loser_moves_to VARCHAR(50),
    winner_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tournament_playoff_slot UNIQUE (tournament_id, slot_name)
);

CREATE INDEX IF NOT EXISTS idx_tournament_playoffs_tourn ON tournament_playoffs(tournament_id);

-- 5. Tournament Tie-Breaker Rules Table (API 193)
CREATE TABLE IF NOT EXISTS tournament_tie_breaker_rules (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE UNIQUE,
    priority_order_json TEXT NOT NULL DEFAULT '["POINTS","MOST_WINS","HEAD_TO_HEAD","NET_RUN_RATE","FAIR_PLAY_POINTS"]',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
