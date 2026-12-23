CREATE TABLE store_branches (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    is_headquarters BOOLEAN NOT NULL DEFAULT FALSE,
    address VARCHAR(400) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_store_branches_single_hq
    ON store_branches (is_headquarters)
    WHERE is_headquarters = TRUE;

ALTER TABLE addresses
    ADD COLUMN latitude DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION;

CREATE TABLE vouchers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    discount_type VARCHAR(20) NOT NULL CHECK (discount_type IN ('PERCENT', 'FIXED')),
    discount_value BIGINT NOT NULL CHECK (discount_value > 0),
    max_discount_amount BIGINT CHECK (max_discount_amount IS NULL OR max_discount_amount > 0),
    min_order_amount BIGINT NOT NULL DEFAULT 0 CHECK (min_order_amount >= 0),
    usage_limit INT NOT NULL CHECK (usage_limit > 0),
    used_count INT NOT NULL DEFAULT 0 CHECK (used_count >= 0 AND used_count <= usage_limit),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_vouchers_code_upper
    ON vouchers (UPPER(code));

ALTER TABLE orders
    ADD COLUMN branch_id BIGINT REFERENCES store_branches(id) ON DELETE SET NULL,
    ADD COLUMN shipping_distance_km DOUBLE PRECISION,
    ADD COLUMN shipping_lat DOUBLE PRECISION,
    ADD COLUMN shipping_lng DOUBLE PRECISION,
    ADD COLUMN shipper_lat DOUBLE PRECISION,
    ADD COLUMN shipper_lng DOUBLE PRECISION,
    ADD COLUMN shipper_location_updated_at TIMESTAMPTZ,
    ADD COLUMN voucher_id BIGINT REFERENCES vouchers(id) ON DELETE SET NULL,
    ADD COLUMN voucher_code VARCHAR(40);
