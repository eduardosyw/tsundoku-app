CREATE TABLE series (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(300) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- "Duna" e "duna" são a mesma série
CREATE UNIQUE INDEX uk_series_name ON series (lower(name));

ALTER TABLE books
    ADD COLUMN series_id     BIGINT,
    ADD COLUMN volume_number NUMERIC(5, 1), -- aceita contos entre volumes, como 1.5
    ADD CONSTRAINT fk_books_series        FOREIGN KEY (series_id) REFERENCES series (id),
    ADD CONSTRAINT ck_books_volume_number CHECK (volume_number >= 0),
    ADD CONSTRAINT ck_books_volume_series CHECK (volume_number IS NULL OR series_id IS NOT NULL),
    -- O volume 1 pode existir em português e em inglês
    ADD CONSTRAINT uk_books_series_volume UNIQUE (series_id, language, volume_number);
