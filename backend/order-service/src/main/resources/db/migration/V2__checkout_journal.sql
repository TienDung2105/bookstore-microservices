ALTER TABLE orders DROP CONSTRAINT orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check CHECK(status IN ('PENDING','CONFIRMED','SHIPPING','COMPLETED','CANCELLING','CANCELLED'));
ALTER TABLE orders ADD COLUMN workflow_key VARCHAR(160) UNIQUE;
CREATE TABLE checkout_attempts(key VARCHAR(160) PRIMARY KEY,user_id BIGINT NOT NULL,request TEXT NOT NULL,state VARCHAR(16) NOT NULL CHECK(state IN ('PREPARING','COMMIT','ABORT','DONE','CANCEL')),snapshot TEXT,order_id BIGINT REFERENCES orders(id),reason TEXT,updated_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE INDEX ix_checkout_recovery ON checkout_attempts(state);
