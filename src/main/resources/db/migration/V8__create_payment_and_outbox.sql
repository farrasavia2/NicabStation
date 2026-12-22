ALTER TABLE orders
    ADD COLUMN paid_at TIMESTAMPTZ;

CREATE TABLE payments (
                          id UUID PRIMARY KEY,

                          order_id UUID NOT NULL UNIQUE REFERENCES orders(id),

                          provider VARCHAR(30) NOT NULL DEFAULT 'MOCK',

                          amount NUMERIC(21,2) NOT NULL,
                          currency VARCHAR(3) NOT NULL,

                          status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

                          paid_at TIMESTAMPTZ,

                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                          CONSTRAINT chk_payment_amount CHECK (amount > 0),

                          CONSTRAINT chk_payment_status CHECK (
                              status IN (
                                         'PENDING',
                                         'PAID',
                                         'REFUND_REQUIRED'
                                  )
                              )
);

CREATE TABLE payment_webhook_events (
                                        event_id UUID PRIMARY KEY,

                                        payment_id UUID NOT NULL REFERENCES payments(id),

                                        payload_hash VARCHAR(64) NOT NULL,

                                        outcome VARCHAR(30) NOT NULL DEFAULT 'PROCESSING',

                                        received_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE outbox_events (
                               id UUID PRIMARY KEY,

                               aggregate_type VARCHAR(50) NOT NULL,
                               aggregate_id UUID NOT NULL,
                               event_type VARCHAR(100) NOT NULL,

                               payload JSONB NOT NULL,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               published_at TIMESTAMPTZ,

                               CONSTRAINT uq_outbox_event
                                   UNIQUE (aggregate_id, event_type)
);

CREATE INDEX idx_outbox_unpublished
    ON outbox_events(created_at, id)
    WHERE published_at IS NULL;