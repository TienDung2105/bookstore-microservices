CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(140) NOT NULL UNIQUE,
    description TEXT NOT NULL DEFAULT '',
    active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE books (
    id BIGSERIAL PRIMARY KEY,
    isbn VARCHAR(20) UNIQUE,
    title VARCHAR(250) NOT NULL,
    author VARCHAR(160) NOT NULL DEFAULT '',
    publisher VARCHAR(160) NOT NULL DEFAULT '',
    published_year INTEGER,
    description TEXT NOT NULL DEFAULT '',
    image_url VARCHAR(1000) NOT NULL DEFAULT '',
    price NUMERIC(12,2) NOT NULL CHECK (price >= 0),
    initial_stock INTEGER NOT NULL DEFAULT 0 CHECK (initial_stock >= 0),
    age_group VARCHAR(60) NOT NULL DEFAULT '',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','ACTIVE','INACTIVE')),
    category_id BIGINT REFERENCES categories(id) ON DELETE RESTRICT
);
CREATE INDEX ix_books_title ON books (lower(title));
CREATE INDEX ix_books_category_id ON books (category_id);
CREATE TABLE collections (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(140) NOT NULL UNIQUE,
    description TEXT NOT NULL DEFAULT '',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE book_collections (
    book_id BIGINT NOT NULL,
    collection_id BIGINT NOT NULL REFERENCES collections(id) ON DELETE RESTRICT,
    PRIMARY KEY (book_id, collection_id)
);
CREATE INDEX ix_book_collections_collection_id ON book_collections (collection_id);
ALTER TABLE books ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE books ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE categories ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE categories ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE collections ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE books ADD COLUMN list_price NUMERIC(12,2) CHECK (list_price IS NULL OR list_price >= 0);
ALTER TABLE books ADD COLUMN pages INTEGER CHECK (pages IS NULL OR pages > 0);
ALTER TABLE books ADD COLUMN dimensions VARCHAR(40) NOT NULL DEFAULT '';

CREATE INDEX ix_books_status_created_at ON books (status, created_at DESC);
