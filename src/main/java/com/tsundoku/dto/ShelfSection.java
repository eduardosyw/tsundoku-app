package com.tsundoku.dto;

import java.util.List;

import com.tsundoku.model.Language;

/** Parte da estante com os livros de um idioma. */
public record ShelfSection(Language language, int bookCount, List<ShelfEntry> entries) {
}
