-- Sem capa própria, a estante monta a capa da série com as dos volumes
ALTER TABLE series
    ADD COLUMN cover_url VARCHAR(1000);
