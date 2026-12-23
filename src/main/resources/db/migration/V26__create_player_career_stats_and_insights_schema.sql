-- ==============================================================================
-- CricAuction Schema Migration V26: Player Career Stats & CricInsights Analytics (Module 11)
-- Supports aggregated career batting stats, bowling stats, fielding stats, MVP points ledger,
-- match performance history, and CricInsights form/trend visualizations.
-- ==============================================================================

-- 1. Player Batting Career Statistics (API 73)
CREATE TABLE IF NOT EXISTS player_batting_stats (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    format VARCHAR(20) NOT NULL DEFAULT 'T20',
    period VARCHAR(20) NOT NULL DEFAULT 'ALL',
    matches INT NOT NULL DEFAULT 0,
    innings INT NOT NULL DEFAULT 0,
    not_outs INT NOT NULL DEFAULT 0,
    runs INT NOT NULL DEFAULT 0,
    highest_score INT NOT NULL DEFAULT 0,
    average NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    strike_rate NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    hundreds INT NOT NULL DEFAULT 0,
    fifties INT NOT NULL DEFAULT 0,
    thirties INT NOT NULL DEFAULT 0,
    fours INT NOT NULL DEFAULT 0,
    sixes INT NOT NULL DEFAULT 0,
    ducks INT NOT NULL DEFAULT 0,
    dismissal_json TEXT NOT NULL DEFAULT '{}',
    form_last5_json TEXT NOT NULL DEFAULT '[]',
    mvp_points INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_player_batting_stat UNIQUE (user_id, format, period)
);

CREATE INDEX IF NOT EXISTS idx_batting_stats_user ON player_batting_stats(user_id, format);

-- 2. Player Bowling Career Statistics (API 74)
CREATE TABLE IF NOT EXISTS player_bowling_stats (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    format VARCHAR(20) NOT NULL DEFAULT 'T20',
    period VARCHAR(20) NOT NULL DEFAULT 'ALL',
    matches INT NOT NULL DEFAULT 0,
    innings INT NOT NULL DEFAULT 0,
    overs NUMERIC(6,1) NOT NULL DEFAULT 0.0,
    maidens INT NOT NULL DEFAULT 0,
    runs INT NOT NULL DEFAULT 0,
    wickets INT NOT NULL DEFAULT 0,
    best_innings VARCHAR(20) DEFAULT '0/0',
    average NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    economy NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    strike_rate NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    four_wicket_hauls INT NOT NULL DEFAULT 0,
    five_wicket_hauls INT NOT NULL DEFAULT 0,
    wides_bowled INT NOT NULL DEFAULT 0,
    noballs INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_player_bowling_stat UNIQUE (user_id, format, period)
);

CREATE INDEX IF NOT EXISTS idx_bowling_stats_user ON player_bowling_stats(user_id, format);

-- 3. Player Fielding Career Statistics (API 75)
CREATE TABLE IF NOT EXISTS player_fielding_stats (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE UNIQUE,
    catches INT NOT NULL DEFAULT 0,
    run_outs INT NOT NULL DEFAULT 0,
    stumpings INT NOT NULL DEFAULT 0,
    direct_hits INT NOT NULL DEFAULT 0,
    dropped_catches INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_fielding_stats_user ON player_fielding_stats(user_id);

-- 4. Player MVP Points Ledger (API 76)
CREATE TABLE IF NOT EXISTS player_mvp_points (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    match_id VARCHAR(50),
    tournament_id VARCHAR(50),
    batting_points INT NOT NULL DEFAULT 0,
    bowling_points INT NOT NULL DEFAULT 0,
    fielding_points INT NOT NULL DEFAULT 0,
    total_points INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_mvp_points_user ON player_mvp_points(user_id);
CREATE INDEX IF NOT EXISTS idx_mvp_points_total ON player_mvp_points(total_points DESC);
