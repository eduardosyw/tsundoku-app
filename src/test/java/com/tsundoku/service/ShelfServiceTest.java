package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class ShelfServiceTest {

	@Mock
	private BookRepository bookRepository;

	@InjectMocks
	private ShelfService service;

	@Test
	void separatesLanguagesWithPortugueseFirst() {
		when(bookRepository.findForShelf(null)).thenReturn(
				List.of(book("Dune", Language.EN), book("Emma", Language.EN), book("Iracema", Language.PT)));

		List<ShelfSection> sections = service.findSections(null);

		assertThat(sections).extracting(ShelfSection::language).containsExactly(Language.PT, Language.EN);
		assertThat(sections).extracting(ShelfSection::bookCount).containsExactly(1, 2);
	}

	@Test
	void omitsLanguagesWithoutBooksInTheSelectedStatus() {
		when(bookRepository.findForShelf(ReadingStatus.LENDO)).thenReturn(List.of(book("Dune", Language.EN)));

		assertThat(service.findSections(ReadingStatus.LENDO)).extracting(ShelfSection::language)
				.containsExactly(Language.EN);
	}

	@Test
	void groupsVolumesOfTheSameSeriesKeepingTheOrder() {
		Series series = new Series("Duna");
		ReflectionTestUtils.setField(series, "id", 1L);
		Book first = volume("Duna", series, "1", ReadingStatus.LIDO);
		Book second = volume("Messias de Duna", series, "2", ReadingStatus.QUERO_LER);
		when(bookRepository.findForShelf(null))
				.thenReturn(List.of(book("Capitães da Areia", Language.PT), first, second, book("Iracema", Language.PT)));

		ShelfSection section = service.findSections(null).getFirst();

		assertThat(section.bookCount()).isEqualTo(4);
		assertThat(section.entries()).extracting(ShelfEntry::isSeries).containsExactly(false, true, false);
		ShelfEntry entry = section.entries().get(1);
		assertThat(entry.seriesName()).isEqualTo("Duna");
		assertThat(entry.books()).extracting(BookCard::title).containsExactly("Duna", "Messias de Duna");
		assertThat(entry.statusCounts()).isEqualTo(Map.of(ReadingStatus.LIDO, 1L, ReadingStatus.QUERO_LER, 1L));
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
