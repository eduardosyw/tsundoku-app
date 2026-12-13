package com.tsundoku.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.client.IsbnSearchClient;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.model.Language;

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
	 * Escolhe uma edição para um livro conhecido só pelo título. É exigente porque a escolha é automática: título,
	 * idioma e autor precisam bater. Entre as edições que servem, prefere o título exato e, depois, a que tem capa.
	 * @param author pode ser nulo
	 */
	public Optional<BookSearchResult> suggest(String title, String author, Language language) {
		String query = author == null ? title : title + " " + author;
		return titleClient.searchByTitle(query).stream()
				.filter(result -> result.language() == null || result.language() == language)
				.filter(result -> Titles.areSame(result.title(), title) || Titles.startsWith(result.title(), title))
				.filter(result -> isSameAuthor(result.author(), author))
				.sorted(Comparator.comparing((BookSearchResult result) -> !Titles.areSame(result.title(), title))
						.thenComparing(result -> result.coverUrl() == null))
				.findFirst()
				.map(this::withCover);
	}

	/** Compara pelo último sobrenome, porque o primeiro nome costuma vir abreviado. Sem um dos autores, aceita. */
	private boolean isSameAuthor(String found, String typed) {
		if (found == null || typed == null) {
			return true;
		}
		String[] names = Titles.normalize(typed).split(" ");
		return List.of(Titles.normalize(found).split(" ")).contains(names[names.length - 1]);
	}

	private BookSearchResult withCover(BookSearchResult result) {
		if (result.coverUrl() != null || result.isbn() == null) {
			return result;
		}
		String coverUrl = findCover(result.isbn(), new ArrayList<>(isbnClients));
		return new BookSearchResult(result.title(), result.author(), result.isbn(), coverUrl, result.pageCount(),
				result.language());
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
