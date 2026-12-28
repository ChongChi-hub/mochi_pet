CREATE TABLE reminders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    pet_id BIGINT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
    vaccination_id BIGINT NOT NULL REFERENCES pet_vaccinations(id) ON DELETE CASCADE,
    remind_at TIMESTAMPTZ NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('EMAIL', 'IN_APP')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'CANCELLED')),
    sent_at TIMESTAMPTZ,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_reminders_active_schedule
    ON reminders (vaccination_id, remind_at, channel)
    WHERE status IN ('PENDING', 'SENT');

CREATE INDEX idx_reminders_status_remind_at
    ON reminders (status, remind_at);

CREATE INDEX idx_reminders_vaccination_id
    ON reminders (vaccination_id);

CREATE INDEX idx_reminders_pet_id
    ON reminders (pet_id);

CREATE INDEX idx_payments_paid_status_type
    ON payments (status, paid_at)
    WHERE paid_at IS NOT NULL;
