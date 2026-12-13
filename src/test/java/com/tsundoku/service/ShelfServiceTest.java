package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.tsundoku.dto.BookCard;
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

	private Book book(String title, Language language) {
		Book book = new Book();
		book.setTitle(title);
		book.setLanguage(language);
		return book;
	}

	private Book volume(String title, Series series, String number, ReadingStatus status) {
		Book book = book(title, Language.PT);
		book.setSeries(series, new BigDecimal(number));
		book.setStatus(status);
		return book;
	}

}
