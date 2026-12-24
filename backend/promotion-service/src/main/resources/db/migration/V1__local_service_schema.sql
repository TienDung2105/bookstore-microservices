CREATE TABLE promotions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    discount_type VARCHAR(20) NOT NULL CHECK (discount_type IN ('percent','fixed')),
    amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    max_discount NUMERIC(12,2) CHECK (max_discount IS NULL OR max_discount >= 0),
    min_order NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (min_order >= 0),
    usage_limit INTEGER CHECK (usage_limit IS NULL OR usage_limit > 0),
    used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (ends_at > starts_at)
);
ALTER TABLE promotions ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE promotions ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
