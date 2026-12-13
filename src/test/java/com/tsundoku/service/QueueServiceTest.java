package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class QueueServiceTest {

	@Mock
	private BookRepository bookRepository;

	@InjectMocks
	private QueueService service;

	/** A fila começa com A, B e C; os números têm um buraco, como depois que um livro sai. */
	private final Book a = book("A", 1);

	private final Book b = book("B", 3);

	private final Book c = book("C", 4);

	private final Book outside = book("D", null);

	@BeforeEach
	void setUp() {
		lenient().when(bookRepository.findByQueuePositionNotNullOrderByQueuePosition()).thenReturn(List.of(a, b, c));
		List<Book> books = List.of(a, b, c, outside);
		for (int i = 0; i < books.size(); i++) {
			lenient().when(bookRepository.findById((long) i)).thenReturn(Optional.of(books.get(i)));
		}
	}

	@ParameterizedTest
	@CsvSource({ "0, UP, ABC", "0, DOWN, BAC", "1, UP, BAC", "1, TOP, BAC", "2, TOP, CAB", "2, DOWN, ABC", "3, TOP, ABC" })
	void movesAndStopsAtTheEnds(Long id, QueueMove move, String expected) {
		service.move(id, move);

		assertThat(order()).isEqualTo(expected);
		assertThat(outside.isQueued()).isFalse();
	}

	@Test
	void addsAtTheEndOnlyOnce() {
		service.add(3L);
		service.add(0L);

		assertThat(order()).isEqualTo("ABCD");
	}

	@ParameterizedTest
	@CsvSource({ "LENDO", "LIDO", "ABANDONADO" })
	void ignoresBooksThatAreNotOnTheWishlist(ReadingStatus status) {
		outside.setStatus(status);

		service.add(3L);

		assertThat(outside.isQueued()).isFalse();
	}

	@Test
	void addsTheUnreadVolumesOfASeriesInOrder() {
		Book finished = book("1", null);
		finished.setStatus(ReadingStatus.LIDO);
		Book second = book("2", null);
		Book third = book("3", null);
		when(bookRepository.findBySeriesIdAndLanguageOrderByVolumeNumber(1L, Language.EN))
				.thenReturn(List.of(finished, b, second, third));

		service.addSeries(1L, Language.EN);

		assertThat(order(a, b, c, finished, second, third)).isEqualTo("ABC23");
	}

	@Test
	void removesOnlyTheChosenBook() {
		service.remove(1L);

		assertThat(order()).isEqualTo("AC");
	}

	@Test
	void startingABookTakesItOutOfTheQueue() {
		a.setStatus(ReadingStatus.LENDO);
		b.setStatus(ReadingStatus.QUERO_LER);

		assertThat(order()).isEqualTo("BC");
	}

	@Test
	void failsWhenBookDoesNotExist() {
		when(bookRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.add(99L)).isInstanceOf(BookNotFoundException.class);
	}

	private String order() {
		return order(a, b, c, outside);
	}

	private String order(Book... books) {
		Stream<Book> queued = Arrays.stream(books).filter(Book::isQueued);
		return queued.sorted(Comparator.comparing(Book::getQueuePosition)).map(Book::getTitle).collect(Collectors.joining());
	}

	private static Book book(String title, Integer position) {
		Book book = new Book();
		book.setTitle(title);
		book.setLanguage(Language.PT);
		book.setStatus(ReadingStatus.QUERO_LER);
		book.setQueuePosition(position);
		return book;
	}

}
