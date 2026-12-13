CREATE TABLE books (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title       VARCHAR(300) NOT NULL,
    author      VARCHAR(300),
    isbn        VARCHAR(13),
    cover_url   VARCHAR(1000),
    page_count  INTEGER,
    language    VARCHAR(2)   NOT NULL,
    genre       VARCHAR(100),
    status      VARCHAR(20)  NOT NULL DEFAULT 'QUERO_LER',
    rating      INTEGER,
    finished_on DATE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_books_isbn       UNIQUE (isbn),
    CONSTRAINT ck_books_page_count CHECK (page_count > 0),
    CONSTRAINT ck_books_language   CHECK (language IN ('PT', 'EN')),
    CONSTRAINT ck_books_status     CHECK (status IN ('QUERO_LER', 'LENDO', 'LIDO', 'ABANDONADO')),
    CONSTRAINT ck_books_rating     CHECK (rating BETWEEN 1 AND 5)
);
