package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.HistoryYear;
import com.tsundoku.model.Book;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

	@Mock
	private BookRepository bookRepository;

	@InjectMocks
	private HistoryService service;

	@Test
	void groupsByYearKeepingTheOrderWithUndatedBooksLast() {
		when(bookRepository.findFinished()).thenReturn(List.of(
				book("Duna", LocalDate.of(2026, 3, 1)),
				book("Emma", LocalDate.of(2026, 1, 15)),
				book("Iracema", LocalDate.of(2024, 12, 31)),
				book("1984", null)));

		List<HistoryYear> years = service.findYears();

		assertThat(years).extracting(HistoryYear::year).containsExactly(2026, 2024, null);
		assertThat(years.getFirst().books()).extracting(BookCard::title).containsExactly("Duna", "Emma");
		assertThat(years.getLast().books()).extracting(BookCard::title).containsExactly("1984");
	}

	@Test
	void returnsNothingWhenNoBookWasFinished() {
		when(bookRepository.findFinished()).thenReturn(List.of());

		assertThat(service.findYears()).isEmpty();
	}

	private Book book(String title, LocalDate finishedOn) {
		Book book = new Book();
		book.setTitle(title);
		book.setFinishedOn(finishedOn);
		return book;
	}

}
