CREATE TABLE notifications (
                               event_id UUID PRIMARY KEY,

                               order_id UUID NOT NULL,
                               buyer_id BIGINT NOT NULL,

                               notification_type VARCHAR(50) NOT NULL,
                               title VARCHAR(200) NOT NULL,
                               message TEXT NOT NULL,

                               is_read BOOLEAN NOT NULL DEFAULT FALSE,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_buyer
    ON notifications(buyer_id, created_at DESC);