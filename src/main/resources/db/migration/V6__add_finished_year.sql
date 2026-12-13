-- O ano basta para o histórico; a data exata continua opcional
ALTER TABLE books
    ADD COLUMN finished_year INTEGER;

UPDATE books SET finished_year = EXTRACT(YEAR FROM finished_on) WHERE finished_on IS NOT NULL;

ALTER TABLE books
    ADD CONSTRAINT ck_books_finished_year
        CHECK (finished_on IS NULL OR finished_year IS NOT DISTINCT FROM EXTRACT(YEAR FROM finished_on));
