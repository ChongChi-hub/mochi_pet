ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check
    CHECK (status IN (
        'PENDING_PAYMENT',
        'CONFIRMED',
        'PROCESSING',
        'READY_FOR_SHIPPING',
        'SHIPPING',
        'DELIVERY_FAILED',
        'COMPLETED',
        'CANCELLED'
    ));

ALTER TABLE orders
    ADD COLUMN delivery_failure_reason VARCHAR(500),
    ADD COLUMN delivery_failed_at TIMESTAMPTZ,
    ADD COLUMN delivery_attempt_count INT NOT NULL DEFAULT 0 CHECK (delivery_attempt_count >= 0);
