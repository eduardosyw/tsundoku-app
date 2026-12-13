package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.client.BookSearchClient;
import com.tsundoku.client.BookSearchException;
import com.tsundoku.client.IsbnSearchClient;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.model.Language;

@ExtendWith(MockitoExtension.class)
class BookSearchServiceTest {

	private static final String ISBN = "9788535914849";

	@Mock
	private BookSearchClient client;

	@Mock
	private IsbnSearchClient secondClient;

	private BookSearchService service;

	@BeforeEach
	void setUp() {
		service = new BookSearchService(client, List.of(client, secondClient));
	}

	@Test
	void searchRecognizesIsbnWithHyphensAndStopsAtTheFirstSourceThatKnowsIt() {
		when(client.searchByIsbn(ISBN)).thenReturn(List.of(result(null)));

		assertThat(service.search("978-85-359-1484-9")).containsExactly(result(null));
		verifyNoInteractions(secondClient);
	}

	@Test
	void searchByIsbnUsesTheSecondSourceWhenTheFirstIsUnavailableOrDoesNotKnowTheBook() {
		when(client.searchByIsbn(ISBN)).thenReturn(List.of()).thenThrow(new BookSearchException("fora do ar", null));
		when(secondClient.searchByIsbn(ISBN)).thenReturn(List.of(result(null)));

		assertThat(service.search(ISBN)).hasSize(1);
		assertThat(service.search(ISBN)).hasSize(1);
	}

	@Test
	void searchByIsbnReportsTheFailureWhenNoSourceFindsTheBook() {
		when(client.searchByIsbn(ISBN)).thenThrow(new BookSearchException("fora do ar", null));

		assertThatThrownBy(() -> service.search(ISBN)).isInstanceOf(BookSearchException.class);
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
	void fillMissingCoversUsesTheSecondSourceWhenTheFirstHasNoCover() {
		BookForm book = book(ISBN, null);
		when(client.searchByIsbn(ISBN)).thenReturn(List.of(result(null)));
		when(secondClient.searchByIsbn(ISBN)).thenReturn(List.of(result("https://capas.example/1984.jpg")));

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
	void fillMissingCoversTriesAnUnavailableSourceOnlyOnce() {
		BookForm first = book(ISBN, null);
		BookForm second = book("9788576573135", null);
		when(client.searchByIsbn(any())).thenThrow(new BookSearchException("fora do ar", null));

		service.fillMissingCovers(List.of(first, second));

		assertThat(first.getCoverUrl()).isNull();
		assertThat(second.getCoverUrl()).isNull();
		verify(client, times(1)).searchByIsbn(any());
		verify(secondClient, times(2)).searchByIsbn(any());
	}

	@Test
	void suggestPrefersTheExactTitleWithCover() {
		when(client.searchByTitle("sapiens")).thenReturn(List.of(found("Sapiens em quadrinhos", "Yuval Harari", Language.PT, "a"),
				found("Sapiens", "Yuval Harari", Language.PT, null), found("Sapiens: Uma história", "Yuval Harari", Language.PT, "b")));

		assertThat(service.suggest("sapiens", null, Language.PT)).get().extracting(BookSearchResult::coverUrl).isEqualTo("b");
	}

	@Test
	void suggestRejectsAnotherAuthorLanguageOrTitle() {
		when(client.searchByTitle("os demônios joe abercrombie")).thenReturn(List.of(
				found("Os demônios", "Fiódor Dostoiévski", Language.PT, "a"),
				found("Os demônios", "Joe Abercrombie", Language.EN, "b"),
				found("Resumo de Os demônios", "Joe Abercrombie", Language.PT, "c")));

		assertThat(service.suggest("os demônios", "joe abercrombie", Language.PT)).isEmpty();
	}

	@Test
	void suggestAcceptsAbbreviatedAuthorAndUnknownLanguage() {
		when(client.searchByTitle("Duna frank herbert")).thenReturn(List.of(found("Duna", "F. Herbert", null, "a")));

		assertThat(service.suggest("Duna", "frank herbert", Language.PT)).isPresent();
	}

	@Test
	void suggestLooksForTheCoverInTheOtherSourcesByIsbn() {
		when(client.searchByTitle("1984")).thenReturn(List.of(found("1984", null, Language.PT, null)));
		when(client.searchByIsbn(ISBN)).thenReturn(List.of());
		when(secondClient.searchByIsbn(ISBN)).thenReturn(List.of(result("https://capas.example/1984.jpg")));

		assertThat(service.suggest("1984", null, Language.PT)).get().extracting(BookSearchResult::coverUrl)
				.isEqualTo("https://capas.example/1984.jpg");
	}

	private BookSearchResult found(String title, String author, Language language, String coverUrl) {
		return new BookSearchResult(title, author, ISBN, coverUrl, null, language);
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
