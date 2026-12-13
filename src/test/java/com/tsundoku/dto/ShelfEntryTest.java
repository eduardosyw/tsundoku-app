package com.tsundoku.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

class ShelfEntryTest {

	@ParameterizedTest(name = "{0} volumes mostram {1} capas")
	@CsvSource({ "1, 1", "2, 2", "5, 5", "10, 10", "14, 10" })
	void coverBooksStartsAtTheFirstVolumeAndStopsAtTheLimit(int volumes, int covers) {
		ShelfEntry entry = new ShelfEntry(1L, "Duna", null, null, volumes(volumes));

		assertThat(entry.coverBooks()).hasSize(covers).isEqualTo(entry.books().subList(0, covers));
	}

	private List<BookCard> volumes(int count) {
		return IntStream.rangeClosed(1, count)
				.mapToObj(number -> new BookCard((long) number, "Volume " + number, null, null, Language.PT,
						ReadingStatus.LIDO, null, null, BigDecimal.valueOf(number), true, null, false, "https://www.amazon.com.br/s?k=Duna"))
				.toList();
	}

}
