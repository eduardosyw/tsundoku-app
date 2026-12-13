package com.tsundoku.service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.client.IsbnSearchClient;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;

@Service
public class BookSearchService {

	private static final Logger log = LoggerFactory.getLogger(BookSearchService.class);

	private final BookSearchClient titleClient;

	private final List<IsbnSearchClient> isbnClients;

	/** @param isbnClients todas as fontes que buscam por ISBN; o Spring entrega a lista na ordem do @Order */
	public BookSearchService(BookSearchClient titleClient, List<IsbnSearchClient> isbnClients) {
		this.titleClient = titleClient;
		this.isbnClients = isbnClients;
	}

	/** Aceita título ou ISBN, com ou sem hífens. */
	public List<BookSearchResult> search(String query) {
		String isbn = Isbn.normalize(query);
		if (isbn == null) {
			return List.of();
		}
		return Isbn.isIsbn(isbn) ? searchByIsbn(isbn) : titleClient.searchByTitle(query.strip());
	}

	/** Fica com a primeira fonte que conhece o livro. Se ninguém conhece e alguma falhou, avisa da falha. */
	private List<BookSearchResult> searchByIsbn(String isbn) {
		BookSearchException failure = null;
		for (IsbnSearchClient client : isbnClients) {
			try {
				List<BookSearchResult> results = client.searchByIsbn(isbn);
				if (!results.isEmpty()) {
					return results;
				}
			}
			catch (BookSearchException ex) {
				failure = ex;
			}
		}
		if (failure != null) {
			throw failure;
		}
		return List.of();
	}

	/**
	 * Preenche a capa dos livros que têm ISBN e estão sem imagem. Só usa o ISBN porque ele identifica a edição; pelo
	 * título, a capa poderia ser de outro livro. Se a busca falhar, os livros seguem sem capa.
	 */
	public void fillMissingCovers(List<BookForm> books) {
		List<IsbnSearchClient> available = new ArrayList<>(isbnClients);
		for (BookForm book : books) {
			String isbn = Isbn.normalize(book.getIsbn());
			if (book.getCoverUrl() == null && Isbn.isIsbn(isbn)) {
				book.setCoverUrl(findCover(isbn, available));
			}
		}
	}

	/** A fonte que falha sai da lista, para os próximos volumes da série não esperarem por ela de novo. */
	private String findCover(String isbn, List<IsbnSearchClient> available) {
		Iterator<IsbnSearchClient> clients = available.iterator();
		while (clients.hasNext()) {
			try {
				for (BookSearchResult result : clients.next().searchByIsbn(isbn)) {
					if (result.coverUrl() != null) {
						return result.coverUrl();
					}
				}
			}
			catch (BookSearchException ex) {
				log.warn("Capa automática: {}", ex.getMessage(), ex);
				clients.remove();
			}
		}
		return null;
	}

}
