package com.tsundoku.client.google;

import java.util.List;
import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.client.CoverUrlSanitizer;
import com.tsundoku.client.google.GoogleBooksResponse.Identifier;
import com.tsundoku.client.google.GoogleBooksResponse.Volume;
import com.tsundoku.client.google.GoogleBooksResponse.VolumeInfo;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.model.Language;

@Component
@Order(1)
public class GoogleBooksClient implements BookSearchClient {

	private static final int MAX_RESULTS = 8;

	private final RestClient restClient;

	public GoogleBooksClient(RestClient googleBooksRestClient) {
		this.restClient = googleBooksRestClient;
	}

	/** O Google às vezes devolve livros sem relação com o ISBN, por isso o resultado é conferido. */
	@Override
	public List<BookSearchResult> searchByIsbn(String isbn) {
		return fetch("isbn:" + isbn).stream()
				.filter(info -> identifiers(info).stream().anyMatch(id -> isbn.equals(id.identifier())))
				.map(this::toResult)
				.toList();
	}

	/**
	 * Dá preferência ao título; se não houver nada, busca os termos em qualquer campo.
	 * Sem aspas de propósito: com elas, "duna frank herbert" traz livros sem relação em vez de nenhum.
	 */
	@Override
	public List<BookSearchResult> searchByTitle(String title) {
		List<VolumeInfo> byTitle = fetch("intitle:" + title);
		List<VolumeInfo> found = byTitle.isEmpty() ? fetch(title) : byTitle;
		return found.stream().map(this::toResult).toList();
	}

	private List<VolumeInfo> fetch(String query) {
		try {
			GoogleBooksResponse response = restClient.get()
					.uri(uri -> uri.path("/volumes")
							.queryParam("q", "{query}")
							.queryParam("printType", "books")
							.queryParam("maxResults", MAX_RESULTS)
							.build(query))
					.retrieve()
					.body(GoogleBooksResponse.class);
			if (response == null || response.items() == null) {
				return List.of();
			}
			return response.items().stream()
					.map(Volume::volumeInfo)
					.filter(info -> info != null && info.title() != null)
					.toList();
		}
		catch (RestClientException ex) {
			throw new BookSearchException("Falha ao consultar o Google Books", ex);
		}
	}

	private BookSearchResult toResult(VolumeInfo info) {
		String author = info.authors() == null ? null : String.join(", ", info.authors());
		String coverUrl = info.imageLinks() == null ? null : CoverUrlSanitizer.sanitize(info.imageLinks().thumbnail());
		Integer pageCount = info.pageCount() == null || info.pageCount() == 0 ? null : info.pageCount();
		return new BookSearchResult(info.title(), author, isbn(info), coverUrl, pageCount, language(info));
	}

	/** Prefere o ISBN-13. O Google também usa outros códigos (OCLC, acervos de bibliotecas), que são ignorados. */
	private String isbn(VolumeInfo info) {
		return identifier(info, "ISBN_13").or(() -> identifier(info, "ISBN_10")).orElse(null);
	}

	private Optional<String> identifier(VolumeInfo info, String type) {
		return identifiers(info).stream().filter(id -> type.equals(id.type())).map(Identifier::identifier).findFirst();
	}

	private List<Identifier> identifiers(VolumeInfo info) {
		return info.industryIdentifiers() == null ? List.of() : info.industryIdentifiers();
	}

	/** O Google informa variações como "pt-BR". Idiomas fora da estante ficam nulos. */
	private Language language(VolumeInfo info) {
		if (info.language() == null) {
			return null;
		}
		return switch (info.language().split("-")[0]) {
			case "pt" -> Language.PT;
			case "en" -> Language.EN;
			default -> null;
		};
	}

}
