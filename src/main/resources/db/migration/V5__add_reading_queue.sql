-- Fila opcional: quem está fora dela fica com a posição vazia
ALTER TABLE books
    ADD COLUMN queue_position INTEGER,
    ADD CONSTRAINT ck_books_queue_status CHECK (queue_position IS NULL OR status = 'QUERO_LER'),
    -- Conferida só no fim da transação, porque ao trocar dois livros de lugar a posição se repete por um instante
    ADD CONSTRAINT uk_books_queue_position UNIQUE (queue_position) DEFERRABLE INITIALLY DEFERRED;
