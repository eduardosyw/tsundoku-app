package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Year;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.History;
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
	void groupsByYearKeepingTheOrderWithBooksWithoutYearLast() {
		Year current = Year.now();
		when(bookRepository.findFinished()).thenReturn(List.of(
				book("Duna", current),
				book("Emma", current),
				book("Iracema", current.minusYears(2)),
				book("1984", null)));

		History history = service.findHistory();

		List<HistoryYear> years = history.years();
		assertThat(history.currentYearCount()).isEqualTo(2);
		assertThat(history.total()).isEqualTo(4);
		assertThat(years).extracting(HistoryYear::year).containsExactly(current, current.minusYears(2), null);
		assertThat(years.getFirst().books()).extracting(BookCard::title).containsExactly("Duna", "Emma");
		assertThat(years.getLast().books()).extracting(BookCard::title).containsExactly("1984");
	}

	@Test
	void returnsNothingWhenNoBookWasFinished() {
		when(bookRepository.findFinished()).thenReturn(List.of());

		assertThat(service.findHistory().years()).isEmpty();
		assertThat(service.findHistory().currentYearCount()).isZero();
	}

	private Book book(String title, Year finishedYear) {
		Book book = new Book();
		book.setTitle(title);
		book.setFinished(finishedYear, null);
		return book;
	}

}
