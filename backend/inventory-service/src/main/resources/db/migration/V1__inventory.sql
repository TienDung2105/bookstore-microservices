CREATE TABLE stocks(book_id BIGINT PRIMARY KEY, stock INTEGER NOT NULL CHECK(stock>=0), low_stock_threshold INTEGER NOT NULL DEFAULT 5 CHECK(low_stock_threshold>=0));
CREATE TABLE stock_reservations(key VARCHAR(160) PRIMARY KEY, payload TEXT NOT NULL, state VARCHAR(20) NOT NULL CHECK(state IN ('RESERVED','RELEASED')), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
