ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_payment_method_check;
ALTER TABLE orders ADD CONSTRAINT orders_payment_method_check CHECK (payment_method IN ('COD', 'PAYOS', 'CASH'));

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS order_channel VARCHAR(20) NOT NULL DEFAULT 'ONLINE';

ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_order_channel_check;
ALTER TABLE orders ADD CONSTRAINT orders_order_channel_check CHECK (order_channel IN ('ONLINE', 'POS'));
