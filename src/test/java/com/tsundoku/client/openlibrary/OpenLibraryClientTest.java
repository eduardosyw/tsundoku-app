package com.tsundoku.client.openlibrary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookSearchResult;

class OpenLibraryClientTest {

	private static final String ISBN = "9788580410327";

	private MockRestServiceServer openLibrary;

	private OpenLibraryClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://openlibrary.test");
		openLibrary = MockRestServiceServer.bindTo(builder).build();
		client = new OpenLibraryClient(builder.build());
	}

	@Test
	void readsAllFieldsOfABook() {
		respond(json("""
				{ "ISBN:9788580410327": { "title": "Temor do Sabio", "number_of_pages": 960,
					"authors": [ { "name": "Patrick Rothfuss", "url": "http://openlibrary.org/authors/OL2830895A" } ],
					"cover": { "small": "https://covers.openlibrary.org/b/id/13111681-S.jpg",
						"large": "https://covers.openlibrary.org/b/id/13111681-L.jpg" } } }"""));

		assertThat(client.searchByIsbn(ISBN)).containsExactly(new BookSearchResult("Temor do Sabio",
				"Patrick Rothfuss", ISBN, "https://covers.openlibrary.org/b/id/13111681-L.jpg", 960, null));
	}

	@Test
	void acceptsBookWithOnlyTheTitle() {
		respond(json("""
				{ "ISBN:9788580410327": { "title": "Temor do Sabio" } }"""));

		assertThat(client.searchByIsbn(ISBN))
				.containsExactly(new BookSearchResult("Temor do Sabio", null, ISBN, null, null, null));
	}

	@Test
	void returnsEmptyListWhenTheIsbnIsUnknown() {
		respond(json("{}"));

		assertThat(client.searchByIsbn(ISBN)).isEmpty();
	}

	@Test
	void translatesServerErrors() {
		respond(withServerError());

		assertThatThrownBy(() -> client.searchByIsbn(ISBN)).isInstanceOf(BookSearchException.class);
	}

	private void respond(ResponseCreator response) {
		openLibrary.expect(queryParam("bibkeys", "ISBN%3A" + ISBN)).andRespond(response);
	}

	private ResponseCreator json(String body) {
		return withSuccess(body, MediaType.APPLICATION_JSON);
	}

}
