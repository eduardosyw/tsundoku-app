ALTER TABLE books
    ADD COLUMN released_in_brazil BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN release_forecast   VARCHAR(100); -- texto livre, como "2º semestre de 2027"
