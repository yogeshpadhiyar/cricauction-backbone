-- ==============================================================================
-- CricAuction Schema Migration V20: Tournament Milestones, Boundary Tracker & Awards (Module 28)
-- Supports IPL-style aggregate counters (Total 4s, 6s, runs, wickets, centuries,
-- fifties, maidens, hat-tricks), and official tournament award leaderboards
-- (Orange Cap, Purple Cap, Most Sixes, Fair Play Award, Tournament MVP).
-- ==============================================================================

-- 1. Tournament Milestones & Boundary Tracker Table (API 195)
CREATE TABLE IF NOT EXISTS tournament_milestones (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE UNIQUE,
    total_matches_played INT NOT NULL DEFAULT 0,
    total_runs_scored INT NOT NULL DEFAULT 0,
    total_fours INT NOT NULL DEFAULT 0,
    total_sixes INT NOT NULL DEFAULT 0,
    centuries_count INT NOT NULL DEFAULT 0,
    fifties_count INT NOT NULL DEFAULT 0,
    hat_tricks_count INT NOT NULL DEFAULT 0,
    maidens_count INT NOT NULL DEFAULT 0,
    highest_team_total_score INT,
    highest_team_total_name VARCHAR(150),
    lowest_team_total_score INT,
    lowest_team_total_name VARCHAR(150),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_tournament_milestones_tourn ON tournament_milestones(tournament_id);

-- 2. Tournament Final Awards & Caps Summary Table (APIs 196, 197, 198, 199)
CREATE TABLE IF NOT EXISTS tournament_awards (
    id BIGSERIAL PRIMARY KEY,
    tournament_id BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE UNIQUE,
    champion_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    champion_team_name VARCHAR(150),
    runner_up_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    runner_up_team_name VARCHAR(150),
    player_of_tournament_name VARCHAR(100),
    player_of_tournament_mvp_points DOUBLE PRECISION,
    orange_cap_player_name VARCHAR(100),
    orange_cap_runs INT,
    purple_cap_player_name VARCHAR(100),
    purple_cap_wickets INT,
    max_sixes_player_name VARCHAR(100),
    max_sixes_count INT,
    fair_play_team_name VARCHAR(150),
    fair_play_score DOUBLE PRECISION,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_tournament_awards_tourn ON tournament_awards(tournament_id);
