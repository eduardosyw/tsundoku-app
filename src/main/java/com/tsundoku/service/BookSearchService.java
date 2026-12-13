package com.tsundoku.service;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;

@Service
public class BookSearchService {

	private static final Logger log = LoggerFactory.getLogger(BookSearchService.class);

	private final BookSearchClient client;

	public BookSearchService(BookSearchClient client) {
		this.client = client;
	}

	/** Aceita título ou ISBN, com ou sem hífens. */
	public List<BookSearchResult> search(String query) {
		String isbn = Isbn.normalize(query);
		if (isbn == null) {
			return List.of();
		}
		return Isbn.isIsbn(isbn) ? client.searchByIsbn(isbn) : client.searchByTitle(query.strip());
	}

	/**
	 * Preenche a capa dos livros que têm ISBN e estão sem imagem. Só usa o ISBN porque ele identifica a edição; pelo
	 * título, a capa poderia ser de outro livro. Se a busca falhar, os livros seguem sem capa.
	 */
	public void fillMissingCovers(List<BookForm> books) {
		try {
			for (BookForm book : books) {
				String isbn = Isbn.normalize(book.getIsbn());
				if (book.getCoverUrl() == null && Isbn.isIsbn(isbn)) {
					book.setCoverUrl(findCover(isbn));
				}
			}
		}
		catch (BookSearchException ex) {
			log.warn("Capa automática indisponível: {}", ex.getMessage(), ex);
		}
	}

	private String findCover(String isbn) {
		return client.searchByIsbn(isbn).stream()
				.map(BookSearchResult::coverUrl)
				.filter(Objects::nonNull)
				.findFirst()
				.orElse(null);
	}

}
