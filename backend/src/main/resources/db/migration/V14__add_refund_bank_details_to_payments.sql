ALTER TABLE payments
    ADD COLUMN refund_bank_code VARCHAR(32),
    ADD COLUMN refund_bank_name VARCHAR(120),
    ADD COLUMN refund_account_number VARCHAR(40),
    ADD COLUMN refund_account_name VARCHAR(120),
    ADD COLUMN refund_submitted_at TIMESTAMPTZ,
    ADD COLUMN refunded_at TIMESTAMPTZ;
