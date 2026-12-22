CREATE TABLE refresh_sessions (
                                  id UUID PRIMARY KEY,
                                  user_id BIGINT NOT NULL REFERENCES users(id),
                                  created_at TIMESTAMPTZ NOT NULL,
                                  expires_at TIMESTAMPTZ NOT NULL,
                                  revoked_at TIMESTAMPTZ,

                                  CHECK (expires_at > created_at)
);

CREATE TABLE refresh_tokens (
                                token_hash VARCHAR(64) PRIMARY KEY,
                                session_id UUID NOT NULL REFERENCES refresh_sessions(id),
                                created_at TIMESTAMPTZ NOT NULL,
                                used_at TIMESTAMPTZ
);

CREATE INDEX idx_refresh_sessions_user_id
    ON refresh_sessions(user_id);

CREATE INDEX idx_refresh_tokens_session_id
    ON refresh_tokens(session_id);