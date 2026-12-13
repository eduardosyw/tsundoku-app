package com.tsundoku.dto;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;

/** Um item da estante: um livro avulso (sem série) ou uma série com seus volumes. */
public record ShelfEntry(Long seriesId, String seriesName, List<BookCard> books) {

	public static ShelfEntry ofBook(BookCard book) {
		return new ShelfEntry(null, null, List.of(book));
	}

	public static ShelfEntry ofSeries(Series series) {
		return new ShelfEntry(series.getId(), series.getName(), new ArrayList<>());
	}

	public boolean isSeries() {
		return seriesId != null;
	}

	public BookCard firstBook() {
		return books.getFirst();
	}

	public Map<ReadingStatus, Long> statusCounts() {
		return books.stream()
				.collect(Collectors.groupingBy(BookCard::status, () -> new EnumMap<>(ReadingStatus.class),
						Collectors.counting()));
	}

}
