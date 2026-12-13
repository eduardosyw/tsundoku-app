package com.tsundoku.dto;

import java.time.Year;
import java.util.List;

/** Livros concluídos em um ano. O ano é nulo para os lidos em que ele não foi informado. */
public record HistoryYear(Year year, List<BookCard> books) {
}
