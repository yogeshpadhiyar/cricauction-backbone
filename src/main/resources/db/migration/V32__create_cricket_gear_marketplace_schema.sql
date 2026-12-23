-- ==============================================================================
-- CricAuction Schema Migration V32: Cricket Gear Marketplace System (Module 17)
-- Supports C2C gear classifieds, multi-photo galleries, search & filters, wishlists, and abuse reports.
-- ==============================================================================

-- 1. Marketplace Listings Table (APIs 119, 121, 122, 123, 124, 127)
CREATE TABLE IF NOT EXISTS marketplace_listings (
    id BIGSERIAL PRIMARY KEY,
    public_id VARCHAR(50) NOT NULL UNIQUE,
    seller_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    brand VARCHAR(100),
    condition VARCHAR(50) NOT NULL DEFAULT 'GOOD',
    price NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    is_negotiable BOOLEAN NOT NULL DEFAULT false,
    city VARCHAR(100) NOT NULL DEFAULT 'Surat',
    state VARCHAR(100) DEFAULT 'Gujarat',
    contact_preference VARCHAR(50) NOT NULL DEFAULT 'IN_APP',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    views_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_marketplace_listings_seller ON marketplace_listings(seller_id);
CREATE INDEX IF NOT EXISTS idx_marketplace_listings_category ON marketplace_listings(category);
CREATE INDEX IF NOT EXISTS idx_marketplace_listings_city ON marketplace_listings(city);
CREATE INDEX IF NOT EXISTS idx_marketplace_listings_status ON marketplace_listings(status);
CREATE INDEX IF NOT EXISTS idx_marketplace_listings_price ON marketplace_listings(price);
CREATE INDEX IF NOT EXISTS idx_marketplace_listings_created ON marketplace_listings(created_at DESC);

-- 2. Marketplace Photos Table (API 120)
CREATE TABLE IF NOT EXISTS marketplace_photos (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    photo_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_marketplace_photos_listing ON marketplace_photos(listing_id);

-- 3. Marketplace Saved / Wishlist Items Table (APIs 125, 126)
CREATE TABLE IF NOT EXISTS marketplace_saved_items (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    listing_id BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_marketplace_saved_user_listing UNIQUE (user_id, listing_id)
);

CREATE INDEX IF NOT EXISTS idx_marketplace_saved_user ON marketplace_saved_items(user_id);
CREATE INDEX IF NOT EXISTS idx_marketplace_saved_listing ON marketplace_saved_items(listing_id);

-- 4. Marketplace Abuse Reports Table (API 128)
CREATE TABLE IF NOT EXISTS marketplace_reports (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    reporter_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason VARCHAR(100) NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_marketplace_reports_listing ON marketplace_reports(listing_id);
CREATE INDEX IF NOT EXISTS idx_marketplace_reports_reporter ON marketplace_reports(reporter_id);
