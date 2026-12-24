ALTER TABLE vouchers
    ADD COLUMN voucher_scope VARCHAR(20) NOT NULL DEFAULT 'ORDER'
        CHECK (voucher_scope IN ('ORDER', 'SHIPPING'));

ALTER TABLE vouchers DROP CONSTRAINT IF EXISTS vouchers_discount_type_check;
ALTER TABLE vouchers ADD CONSTRAINT vouchers_discount_type_check
    CHECK (discount_type IN ('PERCENT', 'FIXED', 'FREE_SHIP'));

ALTER TABLE vouchers DROP CONSTRAINT IF EXISTS vouchers_discount_value_check;
ALTER TABLE vouchers ADD CONSTRAINT vouchers_discount_value_check
    CHECK (
        (discount_type = 'FREE_SHIP' AND discount_value >= 0)
        OR (discount_type IN ('PERCENT', 'FIXED') AND discount_value > 0)
    );

ALTER TABLE orders
    ADD COLUMN shipping_voucher_id BIGINT REFERENCES vouchers(id) ON DELETE SET NULL,
    ADD COLUMN shipping_voucher_code VARCHAR(40),
    ADD COLUMN shipping_discount BIGINT NOT NULL DEFAULT 0 CHECK (shipping_discount >= 0),
    ADD COLUMN shipper_current_road VARCHAR(255);
