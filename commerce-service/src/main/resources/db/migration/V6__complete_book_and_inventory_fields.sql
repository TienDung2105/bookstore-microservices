-- Toàn: bổ sung thông số xuất bản và ngưỡng cảnh báo tồn kho cho sách.
ALTER TABLE books ADD COLUMN list_price NUMERIC(12,2) CHECK (list_price IS NULL OR list_price >= 0);
ALTER TABLE books ADD COLUMN pages INTEGER CHECK (pages IS NULL OR pages > 0);
ALTER TABLE books ADD COLUMN dimensions VARCHAR(40) NOT NULL DEFAULT '';
ALTER TABLE books ADD COLUMN low_stock_threshold INTEGER NOT NULL DEFAULT 5 CHECK (low_stock_threshold >= 0);
CREATE INDEX ix_books_status_created_at ON books (status, created_at DESC);
