CREATE TABLE revoked_tokens (
    token_id VARCHAR(36) PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX ix_revoked_tokens_expires_at ON revoked_tokens (expires_at);
