ALTER TABLE outbox_events
    ADD COLUMN notification_delivered_at TIMESTAMPTZ;

CREATE INDEX idx_pending_notification_delivery
    ON outbox_events(created_at, id)
    WHERE event_type = 'ORDER_PAID'
      AND notification_delivered_at IS NULL;