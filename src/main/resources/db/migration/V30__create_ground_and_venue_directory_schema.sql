-- ==============================================================================
-- CricAuction Schema Migration V30: Ground & Venue Directory System (Module 15)
-- Supports ground listing, photo uploads, ratings & reviews, and venue discovery.
-- ==============================================================================

-- 1. Cricket Grounds & Venues Table (APIs 104, 105, 106, 110)
CREATE TABLE IF NOT EXISTS grounds (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL DEFAULT 'Surat',
    state VARCHAR(100) DEFAULT 'Gujarat',
    latitude NUMERIC(10,6),
    longitude NUMERIC(10,6),
    pitch_types TEXT NOT NULL DEFAULT '["Turf"]',
    facilities TEXT NOT NULL DEFAULT '["Flood lights", "Changing rooms", "Parking"]',
    pitch_count INT NOT NULL DEFAULT 1,
    capacity INT NOT NULL DEFAULT 200,
    contact_name VARCHAR(100),
    contact_mobile VARCHAR(20),
    price_per_hour NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    available_formats TEXT NOT NULL DEFAULT '["T20", "T10", "Box Cricket"]',
    rating NUMERIC(3,2) NOT NULL DEFAULT 0.00,
    reviews_count INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'APPROVED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_grounds_owner ON grounds(owner_id);
CREATE INDEX IF NOT EXISTS idx_grounds_city ON grounds(city);
CREATE INDEX IF NOT EXISTS idx_grounds_status ON grounds(status);
CREATE INDEX IF NOT EXISTS idx_grounds_rating ON grounds(rating DESC);

-- 2. Ground Photos Table (API 107)
CREATE TABLE IF NOT EXISTS ground_photos (
    id BIGSERIAL PRIMARY KEY,
    ground_id BIGINT NOT NULL REFERENCES grounds(id) ON DELETE CASCADE,
    photo_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ground_photos_ground ON ground_photos(ground_id);

-- 3. Ground Reviews Table (APIs 108 & 109)
CREATE TABLE IF NOT EXISTS ground_reviews (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    ground_id BIGINT NOT NULL REFERENCES grounds(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    review TEXT,
    played_at DATE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ground_reviews_ground ON ground_reviews(ground_id);
CREATE INDEX IF NOT EXISTS idx_ground_reviews_user ON ground_reviews(user_id);
