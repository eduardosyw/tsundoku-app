package com.tsundoku.dto;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;

/**
 * Um item da estante: um livro avulso (sem série) ou uma série com seus volumes.
 * @param seriesCoverUrl capa própria da série; sem ela, a estante monta uma com as capas dos volumes
 * @param nextBook volume em leitura ou o próximo a ler, mesmo que os filtros o escondam; nulo se não falta nenhum
 */
public record ShelfEntry(Long seriesId, String seriesName, String seriesCoverUrl, BookCard nextBook, List<BookCard> books) {

	/** Acima disso, a faixa visível de cada capa ficaria fina demais para reconhecer o livro. */
	private static final int MAX_COVERS = 10;

	public static ShelfEntry ofBook(BookCard book) {
		return new ShelfEntry(null, null, null, null, List.of(book));
	}

	public static ShelfEntry ofSeries(Series series, BookCard nextBook) {
		return new ShelfEntry(series.getId(), series.getName(), series.getCoverUrl(), nextBook, new ArrayList<>());
	}

	public boolean isSeries() {
		return seriesId != null;
	}

	public boolean isNext(BookCard book) {
		return nextBook != null && nextBook.id().equals(book.id());
	}

	public boolean canBeQueued() {
		return books.stream().anyMatch(BookCard::canBeQueued);
	}

	public BookCard firstBook() {
		return books.getFirst();
	}

	/** O livro avulso ou, em uma série com volumes por ler, o próximo deles. */
	public BookCard bookToRead() {
		return nextBook == null ? firstBook() : nextBook;
	}

	/** Livros cujas capas formam a montagem da série, do primeiro volume em diante. */
	public List<BookCard> coverBooks() {
		return books.stream().limit(MAX_COVERS).toList();
	}

	public Map<ReadingStatus, Long> statusCounts() {
		return books.stream()
				.collect(Collectors.groupingBy(BookCard::status, () -> new EnumMap<>(ReadingStatus.class),
						Collectors.counting()));
	}

}
