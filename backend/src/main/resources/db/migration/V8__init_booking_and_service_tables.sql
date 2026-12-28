CREATE TABLE services (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('SPA', 'GROOMING', 'HOTEL')),
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE service_price_rules (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    service_id BIGINT NOT NULL REFERENCES services(id) ON DELETE CASCADE,
    species VARCHAR(20) NOT NULL CHECK (species IN ('DOG', 'CAT', 'ALL')),
    min_weight_kg NUMERIC(5,2) NOT NULL CHECK (min_weight_kg >= 0),
    max_weight_kg NUMERIC(5,2) NOT NULL CHECK (max_weight_kg >= min_weight_kg),
    price BIGINT NOT NULL CHECK (price >= 0),
    duration_minutes INT NOT NULL CHECK (duration_minutes > 0)
);

CREATE TABLE staff_shifts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time TIME NOT NULL,
    end_time TIME NOT NULL CHECK (end_time > start_time),
    UNIQUE (staff_id, day_of_week)
);

CREATE TABLE bookings (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    pet_id BIGINT NOT NULL REFERENCES pets(id) ON DELETE RESTRICT,
    service_id BIGINT NOT NULL REFERENCES services(id) ON DELETE RESTRICT,
    groomer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL CHECK (end_time > start_time),
    status VARCHAR(30) NOT NULL CHECK (status IN (
        'PENDING_DEPOSIT',
        'CONFIRMED',
        'CHECKED_IN',
        'IN_PROGRESS',
        'COMPLETED',
        'CANCELLED',
        'EXPIRED',
        'NO_SHOW'
    )),
    total_amount BIGINT NOT NULL CHECK (total_amount >= 0),
    deposit_amount BIGINT NOT NULL CHECK (deposit_amount >= 0 AND deposit_amount <= total_amount),
    hold_expires_at TIMESTAMPTZ NOT NULL,
    note TEXT,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE bookings
    ADD CONSTRAINT no_overlap_per_groomer
    EXCLUDE USING gist (
        groomer_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
    )
    WHERE (status IN ('PENDING_DEPOSIT', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'));

ALTER TABLE payments
    ADD CONSTRAINT fk_payments_booking
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE RESTRICT;

CREATE INDEX idx_service_price_rules_service ON service_price_rules (service_id);
CREATE INDEX idx_staff_shifts_day_staff ON staff_shifts (day_of_week, staff_id);
CREATE INDEX idx_bookings_groomer_start ON bookings (groomer_id, start_time);
CREATE INDEX idx_bookings_customer_start ON bookings (customer_id, start_time DESC);
CREATE INDEX idx_bookings_status_hold ON bookings (status, hold_expires_at);
CREATE INDEX idx_payments_booking_id ON payments (booking_id);
