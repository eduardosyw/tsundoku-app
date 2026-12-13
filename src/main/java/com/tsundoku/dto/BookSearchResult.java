package com.tsundoku.dto;

import com.tsundoku.model.Language;

/** Livro encontrado em uma fonte externa. Só o título é garantido; o resto pode ser nulo. */
public record BookSearchResult(String title, String author, String isbn, String coverUrl, Integer pageCount,
		Language language) {
}
