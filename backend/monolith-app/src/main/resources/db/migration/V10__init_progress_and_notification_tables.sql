CREATE TABLE booking_progress (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    step VARCHAR(30) NOT NULL CHECK (step IN ('CHECKED_IN', 'BATHING', 'DRYING', 'TRIMMING', 'DONE')),
    note TEXT,
    media_url TEXT,
    updated_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_booking_progress_booking_created
    ON booking_progress (booking_id, created_at ASC, id ASC);

CREATE TABLE notifications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL CHECK (type IN ('ORDER', 'BOOKING', 'PROGRESS', 'REMINDER')),
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    link VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_unread_created
    ON notifications (user_id, is_read, created_at DESC, id DESC);
