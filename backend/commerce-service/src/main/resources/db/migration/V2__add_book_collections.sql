CREATE TABLE collections (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(140) NOT NULL UNIQUE,
    description TEXT NOT NULL DEFAULT '',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE book_collections (
    book_id BIGINT NOT NULL REFERENCES books(id) ON DELETE CASCADE,
    collection_id BIGINT NOT NULL REFERENCES collections(id) ON DELETE RESTRICT,
    PRIMARY KEY (book_id, collection_id)
);

CREATE INDEX ix_book_collections_collection_id ON book_collections (collection_id);

