package com.tsundoku.client;

import java.util.List;

import com.tsundoku.dto.BookSearchResult;

/**
 * Fonte externa que encontra um livro pelo ISBN. Cada implementação traduz a resposta da sua API para
 * BookSearchResult. O sistema consulta todas, na ordem definida pelo {@code @Order} de cada uma.
 */
public interface IsbnSearchClient {

	/**
	 * @param isbn ISBN só com dígitos (e o X final do ISBN-10)
	 * @throws BookSearchException se a fonte não responder
	 */
	List<BookSearchResult> searchByIsbn(String isbn);

}
