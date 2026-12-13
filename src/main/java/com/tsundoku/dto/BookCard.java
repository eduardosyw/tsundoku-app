package com.tsundoku.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

/** Dados de um livro exibidos na estante e no histórico. */
public record BookCard(Long id, String title, String author, String coverUrl, Language language, ReadingStatus status,
		Integer rating, LocalDate finishedOn, BigDecimal volumeNumber, boolean releasedInBrazil, String releaseForecast,
		boolean queued, String amazonUrl) {

	public static BookCard from(Book book, String amazonUrl) {
		return new BookCard(book.getId(), book.getTitle(), book.getAuthor(), book.getCoverUrl(), book.getLanguage(),
				book.getStatus(), book.getRating(), book.getFinishedOn(), book.getVolumeNumber(), book.isReleasedInBrazil(),
				book.getReleaseForecast(), book.isQueued(), amazonUrl);
	}

	public boolean canBeQueued() {
		return status == ReadingStatus.QUERO_LER && !queued;
	}

	/** Só vale para português: quem lê em inglês não depende da edição brasileira. */
	public boolean isAwaitingRelease() {
		return language == Language.PT && !releasedInBrazil;
	}

}
