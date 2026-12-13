package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.AdditionalAnswers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.FinishReadingForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

	@Mock
	private BookRepository bookRepository;

	@Mock
	private SeriesRepository seriesRepository;

	@InjectMocks
	private BookService service;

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
		verify(bookRepository, never()).findByIsbn(any());
	}

	@Test
	void createRejectsDuplicateIsbn() {
		when(bookRepository.findByIsbn("9788535914849")).thenReturn(Optional.of(new Book()));

		assertThatThrownBy(() -> service.create(form("978-85-359-1484-9")))
				.isInstanceOfSatisfying(FieldConflictException.class, ex -> assertThat(ex.getField()).isEqualTo("isbn"));
		verify(bookRepository, never()).save(any());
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
	void createUsesExistingSeries() {
		returnSavedBook();
		Series series = series(1L, "Duna");
		when(seriesRepository.findByNameIgnoreCase("duna")).thenReturn(Optional.of(series));

		Book book = service.create(volumeForm("duna", "2"));

		assertThat(book.getSeries()).isSameAs(series);
		assertThat(book.getVolumeNumber()).isEqualByComparingTo("2");
		verify(seriesRepository, never()).save(any());
	}

	@Test
	void createAddsSeriesThatDoesNotExistYet() {
		returnSavedBook();
		when(seriesRepository.findByNameIgnoreCase("Duna")).thenReturn(Optional.empty());
		when(seriesRepository.save(any(Series.class))).then(AdditionalAnswers.returnsFirstArg());

		Book book = service.create(volumeForm("Duna", "1"));

		assertThat(book.getSeries().getName()).isEqualTo("Duna");
	}

	@Test
	void createRejectsVolumeNumberAlreadyUsedInSeries() {
		Book firstVolume = new Book();
		firstVolume.setTitle("Duna");
		when(seriesRepository.findByNameIgnoreCase("Duna")).thenReturn(Optional.of(series(1L, "Duna")));
		when(bookRepository.findBySeriesIdAndLanguageAndVolumeNumber(1L, Language.PT, new BigDecimal("1")))
				.thenReturn(Optional.of(firstVolume));

		assertThatThrownBy(() -> service.create(volumeForm("Duna", "1")))
				.isInstanceOfSatisfying(FieldConflictException.class,
						ex -> assertThat(ex.getField()).isEqualTo("volumeNumber"))
				.hasMessageContaining("“Duna”");
	}

	@Test
	void updateKeepsDateAndRatingWhenBookLeavesFinishedStatus() {
		when(bookRepository.findById(1L)).thenReturn(Optional.of(new Book()));
		BookForm form = form(null);
		form.setStatus(ReadingStatus.LENDO);
		form.setFinishedOn(LocalDate.of(2024, 5, 10));
		form.setRating(4);

		Book book = service.update(1L, form);

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LENDO);
		assertThat(book.getFinishedOn()).isEqualTo(LocalDate.of(2024, 5, 10));
		assertThat(book.getRating()).isEqualTo(4);
	}

	@ParameterizedTest
	@CsvSource({ "false, maio de 2027", "true," })
	void createKeepsTheForecastOnlyWhileTheBookIsNotReleased(boolean released, String expected) {
		returnSavedBook();
		BookForm form = form(null);
		form.setReleasedInBrazil(released);
		form.setReleaseForecast("maio de 2027");

		Book book = service.create(form);

		assertThat(book.isReleasedInBrazil()).isEqualTo(released);
		assertThat(book.getReleaseForecast()).isEqualTo(expected);
	}

	@Test
	void updateStatusKeepsDateAndRating() {
		Book book = finishedBook();
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

		service.updateStatus(1L, ReadingStatus.LENDO);

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LENDO);
		assertThat(book.getFinishedOn()).isEqualTo(LocalDate.of(2024, 5, 10));
		assertThat(book.getRating()).isEqualTo(4);
	}

	@Test
	void finishStoresDateAndRating() {
		Book book = new Book();
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		FinishReadingForm form = new FinishReadingForm();
		form.setFinishedOn(LocalDate.of(2026, 1, 2));
		form.setRating(5);

		service.finish(1L, form);

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LIDO);
		assertThat(book.getFinishedOn()).isEqualTo(LocalDate.of(2026, 1, 2));
		assertThat(book.getRating()).isEqualTo(5);
	}

	@ParameterizedTest
	@CsvSource({ "2026,, 2026", "2026, 2024-05-10, 2024", ", 2024-05-10, 2024", ",," })
	void finishTakesTheYearFromTheDateWhenThereIsOne(Integer year, LocalDate date, Integer expected) {
		Book book = new Book();
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		FinishReadingForm form = new FinishReadingForm();
		form.setFinishedYear(year == null ? null : Year.of(year));
		form.setFinishedOn(date);

		service.finish(1L, form);

		assertThat(book.getFinishedYear()).isEqualTo(expected == null ? null : Year.of(expected));
		assertThat(book.getFinishedOn()).isEqualTo(date);
	}

	@Test
	void finishAcceptsNoDateAndNoRating() {
		Book book = new Book();
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

		service.finish(1L, new FinishReadingForm());

		assertThat(book.getStatus()).isEqualTo(ReadingStatus.LIDO);
		assertThat(book.getFinishedOn()).isNull();
		assertThat(book.getRating()).isNull();
	}

	@Test
	void updateAcceptsTheBooksOwnIsbn() {
		Book book = new Book();
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		when(bookRepository.findByIsbn("9788535914849")).thenReturn(Optional.of(book));

		assertThat(service.update(1L, form("9788535914849")).getIsbn()).isEqualTo("9788535914849");
	}

	@Test
	void updateRejectsIsbnOfAnotherBook() {
		Book book = new Book();
		book.setTitle("Título original");
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		when(bookRepository.findByIsbn("9788535914849")).thenReturn(Optional.of(new Book()));

		assertThatThrownBy(() -> service.update(1L, form("9788535914849"))).isInstanceOf(FieldConflictException.class);
		assertThat(book.getTitle()).isEqualTo("Título original");
	}

	@Test
	void updateRemovesBookFromSeriesAndDeletesSeriesLeftEmpty() {
		Series series = series(1L, "Duna");
		Book book = new Book();
		book.setSeries(series, BigDecimal.ONE);
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		when(bookRepository.existsBySeriesId(1L)).thenReturn(false);

		service.update(1L, volumeForm(null, "1"));

		assertThat(book.getSeries()).isNull();
		assertThat(book.getVolumeNumber()).isNull();
		verify(seriesRepository).delete(series);
	}

	@Test
	void deleteKeepsSeriesThatStillHasBooks() {
		Book book = new Book();
		book.setSeries(series(1L, "Duna"), BigDecimal.ONE);
		when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
		when(bookRepository.existsBySeriesId(1L)).thenReturn(true);

		service.delete(1L);

		verify(bookRepository).delete(book);
		verify(seriesRepository, never()).delete(any());
	}

	@Test
	void deleteFailsWhenBookDoesNotExist() {
		when(bookRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(BookNotFoundException.class);
		verify(bookRepository, never()).delete(any());
	}

	private Book finishedBook() {
		Book book = new Book();
		book.setStatus(ReadingStatus.LIDO);
		book.setFinished(null, LocalDate.of(2024, 5, 10));
		book.setRating(4);
		return book;
	}

	private void returnSavedBook() {
		when(bookRepository.save(any(Book.class))).then(AdditionalAnswers.returnsFirstArg());
	}

	private BookForm form(String isbn) {
		BookForm form = new BookForm();
		form.setTitle("1984");
		form.setIsbn(isbn);
		return form;
	}

	private BookForm volumeForm(String seriesName, String volumeNumber) {
		BookForm form = form(null);
		form.setSeriesName(seriesName);
		form.setVolumeNumber(new BigDecimal(volumeNumber));
		return form;
	}

	private Series series(Long id, String name) {
		Series series = new Series(name);
		ReflectionTestUtils.setField(series, "id", id);
		return series;
	}

}
