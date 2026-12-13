package com.tsundoku.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;

/** Conteúdo do arquivo de backup. Os livros citam a série pelo nome, porque os ids só valem dentro deste banco. */
public record Backup(Instant exportedAt, List<SeriesData> series, List<BookData> books) {

	public record SeriesData(String name, String coverUrl) {

		public static SeriesData from(Series series) {
			return new SeriesData(series.getName(), series.getCoverUrl());
		}

	}

	public record BookData(String title, String author, String isbn, String coverUrl, Integer pageCount, Language language,
			String genre, ReadingStatus status, Integer rating, Year finishedYear, LocalDate finishedOn, boolean releasedInBrazil,
			String releaseForecast, Integer queuePosition, String series, BigDecimal volumeNumber, Instant createdAt) {

		public static BookData from(Book book) {
			return new BookData(book.getTitle(), book.getAuthor(), book.getIsbn(), book.getCoverUrl(), book.getPageCount(),
					book.getLanguage(), book.getGenre(), book.getStatus(), book.getRating(), book.getFinishedYear(), book.getFinishedOn(),
					book.isReleasedInBrazil(), book.getReleaseForecast(), book.getQueuePosition(),
					book.getSeries() == null ? null : book.getSeries().getName(), book.getVolumeNumber(), book.getCreatedAt());
		}

	}

}
