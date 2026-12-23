ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('ADMIN', 'SALES', 'GROOMER', 'SHIPPER', 'CUSTOMER'));

ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check
    CHECK (status IN (
        'PENDING_PAYMENT',
        'CONFIRMED',
        'PROCESSING',
        'READY_FOR_SHIPPING',
        'SHIPPING',
        'COMPLETED',
        'CANCELLED'
    ));

ALTER TABLE orders
    ADD COLUMN shipper_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    ADD COLUMN shipper_assigned_at TIMESTAMPTZ,
    ADD COLUMN delivered_at TIMESTAMPTZ;

CREATE INDEX idx_orders_ready_for_shipping
    ON orders (created_at ASC)
    WHERE status = 'READY_FOR_SHIPPING';

CREATE INDEX idx_orders_shipper_status_created
    ON orders (shipper_id, status, created_at DESC)
    WHERE shipper_id IS NOT NULL;
