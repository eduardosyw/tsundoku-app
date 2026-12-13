package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.AdditionalAnswers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.BookForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

	@Mock
	private BookRepository repository;

	@InjectMocks
	private BookService service;

	@Test
	void findShelfGroupsBooksByLanguageWithPortugueseFirst() {
		when(repository.findAll(any(Sort.class))).thenReturn(
				List.of(book("Dune", Language.EN), book("Emma", Language.EN), book("Iracema", Language.PT)));

		Map<Language, List<BookCard>> shelf = service.findShelf(null);

		assertThat(shelf.keySet()).containsExactly(Language.PT, Language.EN);
		assertThat(shelf.get(Language.PT)).extracting(BookCard::title).containsExactly("Iracema");
		assertThat(shelf.get(Language.EN)).extracting(BookCard::title).containsExactly("Dune", "Emma");
	}

	@Test
	void findShelfFiltersByStatusAndOmitsLanguagesWithoutBooks() {
		when(repository.findByStatus(eq(ReadingStatus.LENDO), any(Sort.class)))
				.thenReturn(List.of(book("Dune", Language.EN)));

		Map<Language, List<BookCard>> shelf = service.findShelf(ReadingStatus.LENDO);

		assertThat(shelf).containsOnlyKeys(Language.EN);
		verify(repository, never()).findAll(any(Sort.class));
	}

	@Test
	void createRemovesHyphensAndSpacesFromIsbn() {
		returnSavedBook();

		Book book = service.create(form("978-85 359-1484-9"));

		assertThat(book.getIsbn()).isEqualTo("9788535914849");
	}

	@Test
	void createUppercasesIsbn10CheckDigit() {
		returnSavedBook();

		Book book = service.create(form("0-8044-2957-x"));

		assertThat(book.getIsbn()).isEqualTo("080442957X");
	}

	@Test
	void createStoresBlankIsbnAsNullWithoutCheckingDuplicates() {
		returnSavedBook();

		Book book = service.create(form(" "));

		assertThat(book.getIsbn()).isNull();
		verify(repository, never()).existsByIsbn(any());
	}

	@Test
	void createRejectsDuplicateIsbn() {
		when(repository.existsByIsbn("9788535914849")).thenReturn(true);

		assertThatThrownBy(() -> service.create(form("978-85-359-1484-9")))
				.isInstanceOf(DuplicateIsbnException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void createAcceptsFinishedBookWithoutDateOrRating() {
		returnSavedBook();
		BookForm form = form(null);
		form.setStatus(ReadingStatus.LIDO);

		Book book = service.create(form);

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LIDO);
		assertThat(book.getFinishedOn()).isNull();
		assertThat(book.getRating()).isNull();
	}

	@Test
	void updateKeepsDateAndRatingWhenBookLeavesFinishedStatus() {
		when(repository.findById(1L)).thenReturn(Optional.of(new Book()));
		BookForm form = form(null);
		form.setStatus(ReadingStatus.LENDO);
		form.setFinishedOn(LocalDate.of(2024, 5, 10));
		form.setRating(4);

		Book book = service.update(1L, form);

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LENDO);
		assertThat(book.getFinishedOn()).isEqualTo(LocalDate.of(2024, 5, 10));
		assertThat(book.getRating()).isEqualTo(4);
	}

	@Test
	void updateRejectsIsbnOfAnotherBook() {
		Book book = new Book();
		book.setTitle("Título original");
		when(repository.findById(1L)).thenReturn(Optional.of(book));
		when(repository.existsByIsbnAndIdNot("9788535914849", 1L)).thenReturn(true);

		assertThatThrownBy(() -> service.update(1L, form("9788535914849")))
				.isInstanceOf(DuplicateIsbnException.class);
		assertThat(book.getTitle()).isEqualTo("Título original");
	}

	@Test
	void deleteFailsWhenBookDoesNotExist() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(BookNotFoundException.class);
		verify(repository, never()).delete(any());
	}

	private void returnSavedBook() {
		when(repository.save(any(Book.class))).then(AdditionalAnswers.returnsFirstArg());
	}

	private Book book(String title, Language language) {
		Book book = new Book();
		book.setTitle(title);
		book.setLanguage(language);
		return book;
	}

	private BookForm form(String isbn) {
		BookForm form = new BookForm();
		form.setTitle("1984");
		form.setIsbn(isbn);
		return form;
	}

}
