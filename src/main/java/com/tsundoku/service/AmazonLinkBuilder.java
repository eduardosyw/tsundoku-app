package com.tsundoku.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.tsundoku.model.Book;

/** Monta o link de busca na Amazon Brasil: pelo ISBN ou, na falta dele, por título e autor. */
final class AmazonLinkBuilder {

	private static final String SEARCH_URL = "https://www.amazon.com.br/s?k=";

	private AmazonLinkBuilder() {
	}

	static String build(Book book) {
		return SEARCH_URL + URLEncoder.encode(searchTerm(book), StandardCharsets.UTF_8);
	}

	private static String searchTerm(Book book) {
		if (book.getIsbn() != null) {
			return book.getIsbn();
		}
		if (book.getAuthor() != null) {
			return book.getTitle() + " " + book.getAuthor();
		}
		return book.getTitle();
	}

}
