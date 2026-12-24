CREATE TABLE cart_users(user_id BIGINT PRIMARY KEY);
CREATE TABLE cart_checkouts(key VARCHAR(160) PRIMARY KEY,user_id BIGINT NOT NULL,payload TEXT NOT NULL,state VARCHAR(16) NOT NULL CHECK(state IN ('FROZEN','CONSUMED','RELEASED')));
CREATE UNIQUE INDEX cart_one_checkout ON cart_checkouts(user_id) WHERE state='FROZEN';
