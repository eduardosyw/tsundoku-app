package com.tsundoku.client.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.model.Language;

class GoogleBooksClientTest {

	private static final String NOTHING_FOUND = """
			{ "kind": "books#volumes", "totalItems": 0 }""";

	private MockRestServiceServer google;

	private GoogleBooksClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://google.test");
		google = MockRestServiceServer.bindTo(builder).build();
		client = new GoogleBooksClient(builder.build());
	}

	@Test
	void readsAllFieldsOfAVolume() {
		expectQuery("intitle:o caminho dos reis", json("""
				{ "totalItems": 1, "items": [ { "id": "66qAEAAAQBAJ", "volumeInfo": {
					"title": "O caminho dos reis", "subtitle": "Livro 1", "authors": [ "Brandon Sanderson", "Outra Pessoa" ],
					"industryIdentifiers": [ { "type": "ISBN_10", "identifier": "6589132852" },
						{ "type": "ISBN_13", "identifier": "9786589132851" } ],
					"pageCount": 1563, "language": "pt-BR",
					"imageLinks": { "thumbnail": "http://books.google.com/books/content?id=1&edge=curl" } } } ] }"""));

		assertThat(client.searchByTitle("o caminho dos reis")).containsExactly(new BookSearchResult("O caminho dos reis",
				"Brandon Sanderson, Outra Pessoa", "9786589132851",
				"https://books.google.com/books/content?id=1&fife=w600", 1563, Language.PT));
	}

	@Test
	void acceptsVolumeWithAlmostNoData() {
		expectQuery("intitle:a santa biblia", json("""
				{ "items": [ { "volumeInfo": { "title": "A Santa Biblia", "pageCount": 0, "language": "da",
					"industryIdentifiers": [ { "type": "OTHER", "identifier": "GENT:900000097904" } ] } } ] }"""));

		assertThat(client.searchByTitle("a santa biblia"))
				.containsExactly(new BookSearchResult("A Santa Biblia", null, null, null, null, null));
	}

	@Test
	void searchesAnyFieldWhenTheTitleIsNotFound() {
		expectQuery("intitle:duna frank herbert", json(NOTHING_FOUND));
		expectQuery("duna frank herbert", json("""
				{ "items": [ { "volumeInfo": { "title": "Duna" } } ] }"""));

		assertThat(client.searchByTitle("duna frank herbert")).extracting(BookSearchResult::title)
				.containsExactly("Duna");
	}

	@Test
	void discardsVolumesWithAnotherIsbn() {
		expectQuery("isbn:9788535914849", json("""
				{ "items": [
					{ "volumeInfo": { "title": "Outro livro",
						"industryIdentifiers": [ { "type": "ISBN_13", "identifier": "9780000000002" } ] } },
					{ "volumeInfo": { "title": "Sem identificador" } },
					{ "volumeInfo": { "title": "1984",
						"industryIdentifiers": [ { "type": "ISBN_13", "identifier": "9788535914849" } ] } } ] }"""));

		assertThat(client.searchByIsbn("9788535914849")).extracting(BookSearchResult::title).containsExactly("1984");
	}

	@Test
	void returnsEmptyListWhenNothingIsFound() {
		expectQuery("isbn:9788580410327", json(NOTHING_FOUND));

		assertThat(client.searchByIsbn("9788580410327")).isEmpty();
	}

	@Test
	void translatesServerErrors() {
		expectQuery("isbn:9788580410327", withServerError());

		assertThatThrownBy(() -> client.searchByIsbn("9788580410327")).isInstanceOf(BookSearchException.class);
	}

	private void expectQuery(String query, ResponseCreator response) {
		String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8).replace("+", "%20");
		google.expect(queryParam("q", encoded)).andRespond(response);
	}

	private ResponseCreator json(String body) {
		return withSuccess(body, MediaType.APPLICATION_JSON);
	}

}
