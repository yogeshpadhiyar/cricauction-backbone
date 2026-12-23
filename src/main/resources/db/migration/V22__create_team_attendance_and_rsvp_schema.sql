-- ==============================================================================
-- CricAuction Schema Migration V22: Team Attendance & Match RSVP Tracker (Module 30)
-- Supports captain attendance polls, one-tap RSVP submissions (Available, Unavailable, Tentative),
-- attendance rosters, push reminders, captain availability overrides, and WhatsApp export summaries.
-- ==============================================================================

-- 1. Match Attendance Polls Table (API 206)
CREATE TABLE IF NOT EXISTS match_attendance_polls (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    created_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rsvp_deadline TIMESTAMP WITH TIME ZONE NOT NULL,
    match_call_time VARCHAR(20) NOT NULL DEFAULT '14:15',
    ground_location VARCHAR(150),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_team_match_poll UNIQUE (team_id, match_id)
);

CREATE INDEX IF NOT EXISTS idx_attendance_polls_team ON match_attendance_polls(team_id);
CREATE INDEX IF NOT EXISTS idx_attendance_polls_match ON match_attendance_polls(match_id);

-- 2. Match Attendance RSVPs Table (APIs 207, 208, 210, 211)
CREATE TABLE IF NOT EXISTS match_attendance_rsvps (
    id BIGSERIAL PRIMARY KEY,
    poll_id BIGINT NOT NULL REFERENCES match_attendance_polls(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    player_id VARCHAR(50) NOT NULL,
    player_name VARCHAR(100),
    role VARCHAR(50) DEFAULT 'Player',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    note VARCHAR(255),
    is_captain_override BOOLEAN NOT NULL DEFAULT FALSE,
    override_reason VARCHAR(255),
    responded_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_poll_player_rsvp UNIQUE (poll_id, player_id)
);

CREATE INDEX IF NOT EXISTS idx_attendance_rsvps_poll ON match_attendance_rsvps(poll_id, status);
CREATE INDEX IF NOT EXISTS idx_attendance_rsvps_team ON match_attendance_rsvps(team_id, match_id);
