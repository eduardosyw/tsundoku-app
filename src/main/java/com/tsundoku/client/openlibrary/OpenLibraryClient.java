package com.tsundoku.client.openlibrary;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.client.IsbnSearchClient;
import com.tsundoku.dto.BookSearchResult;

/** Segunda fonte: tem capas de edições brasileiras que o Google Books não tem. Não precisa de chave. */
@Component
@Order(2)
public class OpenLibraryClient implements IsbnSearchClient {

	private static final ParameterizedTypeReference<Map<String, OpenLibraryBook>> BOOKS_BY_KEY =
			new ParameterizedTypeReference<>() {
			};

	private final RestClient restClient;

	public OpenLibraryClient(RestClient openLibraryRestClient) {
		this.restClient = openLibraryRestClient;
	}

	/** A resposta é um mapa com a própria chave pedida; um ISBN desconhecido traz o mapa vazio. */
	@Override
	public List<BookSearchResult> searchByIsbn(String isbn) {
		String key = "ISBN:" + isbn;
		try {
			Map<String, OpenLibraryBook> books = restClient.get()
					.uri("/api/books?bibkeys={key}&jscmd=data&format=json", key)
					.retrieve()
					.body(BOOKS_BY_KEY);
			OpenLibraryBook book = books == null ? null : books.get(key);
			return book == null || book.title() == null ? List.of() : List.of(toResult(book, isbn));
		}
		catch (RestClientException ex) {
			throw new BookSearchException("Falha ao consultar a Open Library", ex);
		}
	}

	/** O idioma não vem nesta resposta, então fica nulo e o formulário mantém o que já estava escolhido. */
	private BookSearchResult toResult(OpenLibraryBook book, String isbn) {
		String author = book.authors() == null ? null
				: book.authors().stream().map(OpenLibraryBook.Author::name).collect(Collectors.joining(", "));
		String coverUrl = book.cover() == null ? null : book.cover().large();
		return new BookSearchResult(book.title(), author, isbn, coverUrl, book.pageCount(), null);
	}

}
