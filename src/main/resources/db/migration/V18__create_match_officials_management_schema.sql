-- ==============================================================================
-- CricAuction Schema Migration V18: Match Officials Management (Module 26)
-- Supports certified official registrations, fixture assignments (Main Umpire,
-- Leg Umpire, Third Umpire, Scorer), ground check-in, pitch/fair play reports,
-- and captain rating feedback.
-- ==============================================================================

-- 1. Match Officials Assignment & Ground Check-In Table (APIs 180, 181, 183)
CREATE TABLE IF NOT EXISTS match_officials (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    official_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL,
    is_checked_in BOOLEAN NOT NULL DEFAULT FALSE,
    checked_in_at TIMESTAMP WITH TIME ZONE,
    check_in_latitude DOUBLE PRECISION,
    check_in_longitude DOUBLE PRECISION,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_official_role UNIQUE (match_id, role)
);

CREATE INDEX IF NOT EXISTS idx_match_officials_user ON match_officials(official_user_id);
CREATE INDEX IF NOT EXISTS idx_match_officials_match ON match_officials(match_id);

-- 2. Official Certifications & Credentials Table (APIs 184 & 185)
CREATE TABLE IF NOT EXISTS official_certifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    official_type VARCHAR(30) NOT NULL,
    association_name VARCHAR(150) NOT NULL,
    certification_level VARCHAR(50) NOT NULL,
    license_number VARCHAR(100) NOT NULL,
    is_verified BOOLEAN NOT NULL DEFAULT TRUE,
    city VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_official_user_type UNIQUE (user_id, official_type)
);

CREATE INDEX IF NOT EXISTS idx_official_cert_type_city ON official_certifications(official_type, city);

-- 3. Match Post-Match Reports & Fair Play Table (API 182)
CREATE TABLE IF NOT EXISTS match_reports (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE UNIQUE,
    submitted_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    pitch_rating VARCHAR(30) NOT NULL DEFAULT 'GOOD',
    outfield_rating VARCHAR(30) NOT NULL DEFAULT 'GOOD',
    fair_play_scores_json TEXT NOT NULL DEFAULT '[]',
    disciplinary_incidents_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_match_reports_match ON match_reports(match_id);

-- 4. Official Ratings & Captain Feedback Table (API 186)
CREATE TABLE IF NOT EXISTS official_ratings (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    official_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rated_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    feedback VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_match_official_rater UNIQUE (match_id, official_user_id, rated_by_user_id)
);

CREATE INDEX IF NOT EXISTS idx_official_ratings_official ON official_ratings(official_user_id);
