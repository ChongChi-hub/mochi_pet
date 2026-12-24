ALTER TABLE users
    ADD COLUMN IF NOT EXISTS total_spent BIGINT NOT NULL DEFAULT 0 CHECK (total_spent >= 0),
    ADD COLUMN IF NOT EXISTS membership_tier VARCHAR(20) NOT NULL DEFAULT 'BRONZE';

ALTER TABLE users DROP CONSTRAINT IF EXISTS users_membership_tier_check;
ALTER TABLE users ADD CONSTRAINT users_membership_tier_check
    CHECK (membership_tier IN ('BRONZE', 'SILVER', 'GOLD', 'PLATINUM', 'DIAMOND'));

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS member_discount BIGINT NOT NULL DEFAULT 0 CHECK (member_discount >= 0),
    ADD COLUMN IF NOT EXISTS member_tier VARCHAR(20),
    ADD COLUMN IF NOT EXISTS created_by_staff_id BIGINT REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE bookings
    ADD COLUMN IF NOT EXISTS original_amount BIGINT,
    ADD COLUMN IF NOT EXISTS member_discount BIGINT NOT NULL DEFAULT 0 CHECK (member_discount >= 0),
    ADD COLUMN IF NOT EXISTS member_tier VARCHAR(20);

UPDATE bookings SET original_amount = total_amount WHERE original_amount IS NULL;
ALTER TABLE bookings ALTER COLUMN original_amount SET NOT NULL;

CREATE TABLE membership_transactions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    source_type VARCHAR(30) NOT NULL CHECK (source_type IN ('ORDER_ONLINE', 'ORDER_POS', 'SPA_BOOKING')),
    source_id BIGINT NOT NULL,
    source_code VARCHAR(40) NOT NULL,
    amount BIGINT NOT NULL CHECK (amount > 0),
    tier_before VARCHAR(20) NOT NULL,
    tier_after VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (source_type, source_id)
);

CREATE INDEX idx_membership_tx_user_created ON membership_transactions (user_id, created_at DESC);
CREATE INDEX idx_users_customer_phone ON users (phone) WHERE role = 'CUSTOMER' AND status = 'ACTIVE';
