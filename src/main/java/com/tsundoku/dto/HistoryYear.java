package com.tsundoku.dto;

import java.util.List;

/** Livros concluídos em um ano. O ano é nulo para os lidos sem data de conclusão. */
public record HistoryYear(Integer year, List<BookCard> books) {
}
