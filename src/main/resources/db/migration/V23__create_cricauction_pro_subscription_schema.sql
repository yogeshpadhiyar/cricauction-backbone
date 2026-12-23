-- ==============================================================================
-- CricAuction Schema Migration V23: CricAuction Pro Subscription & Monetization (Module 31)
-- Supports tiered subscription memberships (Pro Monthly, Pro Annual), payment gateway orders,
-- digital signature payment verification, feature gating, auto-renew cancellation, and webhook telemetry.
-- ==============================================================================

-- 1. Subscription Plans Table (API 212)
CREATE TABLE IF NOT EXISTS subscription_plans (
    id BIGSERIAL PRIMARY KEY,
    plan_id VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price_inr INT NOT NULL,
    billing_cycle VARCHAR(20) NOT NULL,
    discount_percent INT DEFAULT 0,
    features_json TEXT NOT NULL DEFAULT '[]',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Seed standard Pro subscription plans
INSERT INTO subscription_plans (plan_id, name, price_inr, billing_cycle, discount_percent, features_json, is_active)
VALUES
('plan_pro_monthly', 'CricAuction Pro Monthly', 99, 'MONTHLY', 0, '["Ad-Free Experience", "Deep CricInsights", "H2H Faceoff Tool"]', true),
('plan_pro_annual', 'CricAuction Pro Annual', 599, 'ANNUAL', 50, '["Ad-Free", "Deep CricInsights", "Custom App Themes", "PDF Reports"]', true)
ON CONFLICT (plan_id) DO NOTHING;

-- 2. Subscription Payment Orders Table (API 213)
CREATE TABLE IF NOT EXISTS subscription_payment_orders (
    id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(100) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    plan_id VARCHAR(50) NOT NULL REFERENCES subscription_plans(plan_id) ON DELETE CASCADE,
    amount INT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    gateway VARCHAR(50) NOT NULL DEFAULT 'RAZORPAY',
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sub_orders_user ON subscription_payment_orders(user_id);

-- 3. User Active Subscriptions Table (APIs 214, 215, 216, 217)
CREATE TABLE IF NOT EXISTS user_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE UNIQUE,
    plan_id VARCHAR(50) NOT NULL REFERENCES subscription_plans(plan_id) ON DELETE CASCADE,
    order_id VARCHAR(100) REFERENCES subscription_payment_orders(order_id) ON DELETE SET NULL,
    payment_id VARCHAR(100),
    gateway VARCHAR(50) NOT NULL DEFAULT 'RAZORPAY',
    is_pro BOOLEAN NOT NULL DEFAULT TRUE,
    auto_renew BOOLEAN NOT NULL DEFAULT TRUE,
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_user_subscriptions_valid ON user_subscriptions(user_id, is_pro, valid_until);
