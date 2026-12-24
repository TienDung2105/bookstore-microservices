-- Khánh: định danh và khôi phục mật khẩu.
CREATE UNIQUE INDEX ux_users_phone ON users (phone) WHERE phone IS NOT NULL AND phone <> '';

CREATE TABLE password_reset_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    code_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_password_reset_codes_user ON password_reset_codes (user_id, created_at DESC);
