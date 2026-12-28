-- Stage 1 microservices decoupling: Outbox/Idempotency tables and additive read snapshots
CREATE TABLE IF NOT EXISTS outbox_events (
    id              BIGSERIAL PRIMARY KEY,
    event_id        VARCHAR(64) NOT NULL UNIQUE,
    aggregate_type  VARCHAR(60) NOT NULL,
    aggregate_id    VARCHAR(64) NOT NULL,
    event_type      VARCHAR(80) NOT NULL,
    topic           VARCHAR(120) NOT NULL,
    payload_json    TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,
    retry_count     INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_outbox_events_unpublished
    ON outbox_events (published_at, created_at)
    WHERE published_at IS NULL;

CREATE TABLE IF NOT EXISTS processed_events (
    event_id        VARCHAR(64) NOT NULL,
    consumer_group  VARCHAR(80) NOT NULL,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (event_id, consumer_group)
);

-- Commerce snapshots (eliminates runtime joins to users/branches across services)
ALTER TABLE orders ADD COLUMN IF NOT EXISTS shipper_name VARCHAR(150);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS shipper_phone VARCHAR(30);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS branch_name VARCHAR(150);

UPDATE orders o
SET shipper_name = u.full_name,
    shipper_phone = u.phone
FROM users u
WHERE o.shipper_id = u.id
  AND o.shipper_name IS NULL;

UPDATE orders o
SET branch_name = b.name
FROM store_branches b
WHERE o.branch_id = b.id
  AND o.branch_name IS NULL;

ALTER TABLE product_reviews ADD COLUMN IF NOT EXISTS author_name VARCHAR(150);

UPDATE product_reviews pr
SET author_name = u.full_name
FROM users u
WHERE pr.customer_id = u.id
  AND pr.author_name IS NULL;

-- Booking snapshots (eliminates runtime joins to users/pets across services)
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS customer_name VARCHAR(150);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS customer_phone VARCHAR(30);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS pet_name VARCHAR(120);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS pet_species VARCHAR(20);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS pet_weight_kg NUMERIC(5,2);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS groomer_name VARCHAR(150);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS groomer_email VARCHAR(255);

UPDATE bookings b
SET customer_name = c.full_name,
    customer_phone = c.phone
FROM users c
WHERE b.customer_id = c.id
  AND b.customer_name IS NULL;

UPDATE bookings b
SET pet_name = p.name,
    pet_species = p.species,
    pet_weight_kg = p.weight_kg
FROM pets p
WHERE b.pet_id = p.id
  AND b.pet_name IS NULL;

UPDATE bookings b
SET groomer_name = g.full_name,
    groomer_email = g.email
FROM users g
WHERE b.groomer_id = g.id
  AND b.groomer_name IS NULL;

-- Payment snapshots (eliminates joins to orders/bookings/users)
ALTER TABLE payments ADD COLUMN IF NOT EXISTS order_code VARCHAR(40);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS booking_code VARCHAR(40);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS user_id BIGINT;

UPDATE payments pay
SET order_code = o.code,
    user_id = o.user_id
FROM orders o
WHERE pay.order_id = o.id
  AND pay.order_code IS NULL;

UPDATE payments pay
SET booking_code = b.code,
    user_id = b.customer_id
FROM bookings b
WHERE pay.booking_id = b.id
  AND pay.booking_code IS NULL;

-- Support snapshots (eliminates joins to users)
ALTER TABLE support_tickets ADD COLUMN IF NOT EXISTS customer_name VARCHAR(150);
ALTER TABLE support_tickets ADD COLUMN IF NOT EXISTS customer_email VARCHAR(255);
ALTER TABLE support_messages ADD COLUMN IF NOT EXISTS sender_name VARCHAR(150);

UPDATE support_tickets st
SET customer_name = u.full_name,
    customer_email = u.email
FROM users u
WHERE st.customer_id = u.id
  AND st.customer_name IS NULL;

UPDATE support_messages sm
SET sender_name = u.full_name
FROM users u
WHERE sm.sender_id = u.id
  AND sm.sender_name IS NULL;
