-- Dũng: thông tin bổ sung cho đặt hàng (UC06) và xử lý đơn (UC15).
ALTER TABLE orders ADD COLUMN note VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE orders ADD COLUMN shipping_fee NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0);
ALTER TABLE orders ADD COLUMN payment_method VARCHAR(20) NOT NULL DEFAULT 'COD' CHECK (payment_method IN ('COD'));
ALTER TABLE orders ADD COLUMN cancel_reason VARCHAR(255);
ALTER TABLE order_items ADD COLUMN image_url VARCHAR(1000) NOT NULL DEFAULT '';
CREATE INDEX ix_orders_user_id_created_at ON orders (user_id, created_at DESC);
