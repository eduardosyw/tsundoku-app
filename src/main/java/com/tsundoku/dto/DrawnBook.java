package com.tsundoku.dto;

/**
 * Livro sorteado como próxima leitura.
 * @param seriesName nulo em livro avulso
 * @param hasOthers se há mais livros para sortear com os mesmos filtros
 */
public record DrawnBook(BookCard book, String seriesName, boolean hasOthers) {
}
