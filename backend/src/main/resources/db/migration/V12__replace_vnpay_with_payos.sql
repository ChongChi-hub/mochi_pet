UPDATE orders SET payment_method = 'PAYOS' WHERE payment_method = 'VNPAY';
UPDATE payments SET provider = 'PAYOS' WHERE provider = 'VNPAY';

ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_payment_method_check;
ALTER TABLE orders ADD CONSTRAINT orders_payment_method_check CHECK (payment_method IN ('COD', 'PAYOS'));

ALTER TABLE payments DROP CONSTRAINT IF EXISTS payments_provider_check;
ALTER TABLE payments ADD CONSTRAINT payments_provider_check CHECK (provider IN ('PAYOS', 'COD', 'CASH'));
