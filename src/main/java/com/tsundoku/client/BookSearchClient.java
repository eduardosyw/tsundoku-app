package com.tsundoku.client;

import java.util.List;

import com.tsundoku.dto.BookSearchResult;

/** Fonte externa de dados de livros. Cada implementação traduz a resposta da sua API para BookSearchResult. */
public interface BookSearchClient {

	/**
	 * @param isbn ISBN só com dígitos (e o X final do ISBN-10)
	 * @throws BookSearchException se a fonte não responder
	 */
	List<BookSearchResult> searchByIsbn(String isbn);

	/** @throws BookSearchException se a fonte não responder */
	List<BookSearchResult> searchByTitle(String title);

}
