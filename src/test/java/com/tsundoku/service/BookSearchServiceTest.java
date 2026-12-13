package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;

@ExtendWith(MockitoExtension.class)
class BookSearchServiceTest {

	private static final String ISBN = "9788535914849";

	@Mock
	private BookSearchClient client;

	@InjectMocks
	private BookSearchService service;

	@Test
	void searchRecognizesIsbnWithHyphens() {
		service.search("978-85-359-1484-9");

		verify(client).searchByIsbn(ISBN);
	}

	@Test
	void searchTreatsShortNumberAsTitle() {
		service.search(" 1984 ");

		verify(client).searchByTitle("1984");
	}

	@Test
	void searchIgnoresBlankQuery() {
		assertThat(service.search("  ")).isEmpty();
		verifyNoInteractions(client);
	}

	@Test
	void fillMissingCoversUsesTheFirstResultThatHasACover() {
		BookForm book = book("978-85-359-1484-9", null);
		when(client.searchByIsbn(ISBN)).thenReturn(List.of(result(null), result("https://capas.example/1984.jpg")));

		service.fillMissingCovers(List.of(book));

		assertThat(book.getCoverUrl()).isEqualTo("https://capas.example/1984.jpg");
	}

	@Test
	void fillMissingCoversLeavesBookWithoutCoverWhenNothingIsFound() {
		BookForm book = book(ISBN, null);
		when(client.searchByIsbn(ISBN)).thenReturn(List.of());

		service.fillMissingCovers(List.of(book));

		assertThat(book.getCoverUrl()).isNull();
	}

	@Test
	void fillMissingCoversSkipsBooksWithCoverOrWithoutIsbn() {
		BookForm withCover = book(ISBN, "https://capas.example/minha.jpg");
		BookForm withoutIsbn = book(null, null);

		service.fillMissingCovers(List.of(withCover, withoutIsbn));

		assertThat(withCover.getCoverUrl()).isEqualTo("https://capas.example/minha.jpg");
		verifyNoInteractions(client);
	}

	@Test
	void fillMissingCoversStopsWithoutFailingWhenTheSourceIsUnavailable() {
		BookForm first = book(ISBN, null);
		BookForm second = book("9788576573135", null);
		when(client.searchByIsbn(ISBN)).thenThrow(new BookSearchException("fora do ar", null));

		service.fillMissingCovers(List.of(first, second));

		assertThat(first.getCoverUrl()).isNull();
		assertThat(second.getCoverUrl()).isNull();
	}

	private BookForm book(String isbn, String coverUrl) {
		BookForm form = new BookForm();
		form.setIsbn(isbn);
		form.setCoverUrl(coverUrl);
		return form;
	}

	private BookSearchResult result(String coverUrl) {
		return new BookSearchResult("1984", null, ISBN, coverUrl, null, null);
	}

}
