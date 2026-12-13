package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.DrawnBook;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfFilter;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class ShelfServiceTest {

	private static final ShelfFilter ALL = new ShelfFilter(null, null, null, null);

	@Mock
	private BookRepository bookRepository;

	@InjectMocks
	private ShelfService service;

	@Test
	void separatesLanguagesWithPortugueseFirst() {
		when(bookRepository.findForShelf(null, null, null, false)).thenReturn(
				List.of(book("Dune", Language.EN), book("Emma", Language.EN), book("Iracema", Language.PT)));

		List<ShelfSection> sections = service.findSections(ALL);

		assertThat(sections).extracting(ShelfSection::language).containsExactly(Language.PT, Language.EN);
		assertThat(sections).extracting(ShelfSection::bookCount).containsExactly(1, 2);
	}

	@Test
	void omitsLanguagesWithoutBooksInTheSelectedStatus() {
		when(bookRepository.findForShelf(ReadingStatus.LENDO, null, null, false)).thenReturn(List.of(book("Dune", Language.EN)));

		assertThat(service.findSections(ALL.withStatus(ReadingStatus.LENDO))).extracting(ShelfSection::language)
				.containsExactly(Language.EN);
	}

	@Test
	void groupsVolumesOfTheSameSeriesKeepingTheOrder() {
		Series series = new Series("Duna");
		series.setCoverUrl("https://capas.example/duna.jpg");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book first = volume("Duna", series, "1", ReadingStatus.LIDO);
		Book second = volume("Messias de Duna", series, "2", ReadingStatus.QUERO_LER);
		when(bookRepository.findForShelf(null, null, null, false))
				.thenReturn(List.of(book("Capitães da Areia", Language.PT), first, second, book("Iracema", Language.PT)));

		ShelfSection section = service.findSections(ALL).getFirst();

		assertThat(section.bookCount()).isEqualTo(4);
		assertThat(section.entries()).extracting(ShelfEntry::isSeries).containsExactly(false, true, false);
		ShelfEntry entry = section.entries().get(1);
		assertThat(entry.seriesName()).isEqualTo("Duna");
		assertThat(entry.seriesCoverUrl()).isEqualTo("https://capas.example/duna.jpg");
		assertThat(entry.books()).extracting(BookCard::title).containsExactly("Duna", "Messias de Duna");
		assertThat(entry.statusCounts()).isEqualTo(Map.of(ReadingStatus.LIDO, 1L, ReadingStatus.QUERO_LER, 1L));
	}

	/** Cada volume é "número:status"; o "-" é um volume sem número. */
	@ParameterizedTest
	@CsvSource({ "1:LIDO 3:QUERO_LER 2:QUERO_LER, 2", "1:QUERO_LER 3:LENDO, 3", "1:ABANDONADO 1.5:QUERO_LER 2:QUERO_LER, 1.5",
			"-:QUERO_LER 4:QUERO_LER, 4", "-:QUERO_LER 1:LIDO, -", "1:LIDO 2:ABANDONADO," })
	void showsTheNextVolumeEvenWhenTheTabHidesIt(String volumes, String expected) {
		Series series = new Series("Duna");
		ReflectionTestUtils.setField(series, "id", 1L);
		List<Book> all = Stream.of(volumes.split(" ")).map(text -> text.split(":"))
				.map(parts -> volume(parts[0], series, parts[0].equals("-") ? null : parts[0], ReadingStatus.valueOf(parts[1])))
				.toList();
		Book finished = volume("Lido", series, "0", ReadingStatus.LIDO);
		when(bookRepository.findForShelf(ReadingStatus.LIDO, null, null, false)).thenReturn(List.of(finished));
		when(bookRepository.findBySeriesNotNullAndStatusIn(List.of(ReadingStatus.LENDO, ReadingStatus.QUERO_LER))).thenReturn(
				all.stream().filter(book -> book.getStatus() == ReadingStatus.LENDO || book.getStatus() == ReadingStatus.QUERO_LER)
						.toList());

		BookCard next = service.findSections(ALL.withStatus(ReadingStatus.LIDO)).getFirst().entries().getFirst().nextBook();

		assertThat(next == null ? null : next.title()).isEqualTo(expected);
	}

	@Test
	void eachLanguageOfASeriesHasItsOwnNextVolume() {
		Series series = new Series("Duna");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book portuguese = volume("Messias de Duna", series, "2", ReadingStatus.QUERO_LER);
		Book english = volume("Dune", series, "1", ReadingStatus.QUERO_LER);
		english.setLanguage(Language.EN);
		when(bookRepository.findForShelf(null, null, null, false)).thenReturn(List.of(portuguese, english));
		when(bookRepository.findBySeriesNotNullAndStatusIn(any())).thenReturn(List.of(portuguese, english));

		assertThat(service.findSections(ALL)).extracting(section -> section.entries().getFirst().nextBook().title())
				.containsExactly("Messias de Duna", "Dune");
	}

	@ParameterizedTest
	@CsvSource({ "MEMORIAS, Memórias do subsolo", "dostoievski, Memórias do subsolo", "tempestades, O caminho dos reis",
			"reis sanderson, O caminho dos reis", "reis dostoievski,", "!!, Memórias do subsolo" })
	void searchesTitleAuthorAndSeriesIgnoringAccents(String query, String firstTitle) {
		Book memories = book("Memórias do subsolo", Language.PT);
		memories.setAuthor("Fiódor Dostoiévski");
		Series series = new Series("Os Relatos da Guerra das Tempestades");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book kings = volume("O caminho dos reis", series, "1", ReadingStatus.QUERO_LER);
		kings.setAuthor("Brandon Sanderson");
		when(bookRepository.findForShelf(null, null, null, false)).thenReturn(List.of(memories, kings));

		List<ShelfSection> sections = service.findSections(new ShelfFilter(null, query, null, null));

		assertThat(sections.stream().flatMap(section -> section.entries().stream()).map(entry -> entry.firstBook().title())
				.findFirst().orElse(null)).isEqualTo(firstTitle);
	}

	@Test
	void combinesTheOtherFiltersInTheDatabase() {
		service.findSections(new ShelfFilter(ReadingStatus.LIDO, "duna", Language.EN, "Fantasia"));
		service.findSections(new ShelfFilter(null, null, null, ShelfFilter.WITHOUT_GENRE));

		verify(bookRepository).findForShelf(ReadingStatus.LIDO, Language.EN, "Fantasia", false);
		verify(bookRepository).findForShelf(null, null, null, true);
	}

	@Test
	void drawsTheNextVolumeOfASeriesAndNeverALaterOne() {
		Series series = new Series("Duna");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book third = volume("Filhos de Duna", series, "3", ReadingStatus.QUERO_LER);
		Book second = volume("Messias de Duna", series, "2", ReadingStatus.QUERO_LER);
		ReflectionTestUtils.setField(second, "id", 2L);
		returnWishlist(third, second);
		when(bookRepository.findBySeriesNotNullAndStatusIn(any())).thenReturn(List.of(third, second));

		DrawnBook drawn = service.draw(ALL, 2L).orElseThrow();

		assertThat(drawn.book().title()).isEqualTo("Messias de Duna");
		assertThat(drawn.seriesName()).isEqualTo("Duna");
		assertThat(drawn.hasOthers()).isFalse();
	}

	@RepeatedTest(20)
	void drawDoesNotRepeatTheLastBook() {
		Book emma = wish("Emma", 1L);
		Book iracema = wish("Iracema", 2L);
		returnWishlist(emma, iracema);

		DrawnBook drawn = service.draw(ALL, 1L).orElseThrow();

		assertThat(drawn.book().title()).isEqualTo("Iracema");
		assertThat(drawn.hasOthers()).isTrue();
	}

	@Test
	void drawSkipsBooksNotReleasedAndSeriesBeingRead() {
		Series series = new Series("Duna");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book reading = volume("Duna", series, "1", ReadingStatus.LENDO);
		Book second = volume("Messias de Duna", series, "2", ReadingStatus.QUERO_LER);
		Book notReleased = wish("Iracema", 3L);
		notReleased.setRelease(false, null);
		returnWishlist(second, notReleased);
		when(bookRepository.findBySeriesNotNullAndStatusIn(any())).thenReturn(List.of(reading, second));

		assertThat(service.draw(ALL, null)).isEmpty();
	}

	private void returnWishlist(Book... books) {
		when(bookRepository.findForShelf(ReadingStatus.QUERO_LER, null, null, false)).thenReturn(List.of(books));
	}

	private Book wish(String title, Long id) {
		Book book = book(title, Language.PT);
		book.setStatus(ReadingStatus.QUERO_LER);
		ReflectionTestUtils.setField(book, "id", id);
		return book;
	}

	private Book book(String title, Language language) {
		Book book = new Book();
		book.setTitle(title);
		book.setLanguage(language);
		return book;
	}

	private Book volume(String title, Series series, String number, ReadingStatus status) {
		Book book = book(title, Language.PT);
		book.setSeries(series, number == null ? null : new BigDecimal(number));
		book.setStatus(status);
		return book;
	}

}
