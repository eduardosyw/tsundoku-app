package com.tsundoku.dto;

import java.math.BigDecimal;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

/** Dados de um livro exibidos na estante. */
public record BookCard(Long id, String title, String author, String coverUrl, Language language, ReadingStatus status,
		Integer rating, BigDecimal volumeNumber, String amazonUrl) {

	public static BookCard from(Book book, String amazonUrl) {
		return new BookCard(book.getId(), book.getTitle(), book.getAuthor(), book.getCoverUrl(), book.getLanguage(),
				book.getStatus(), book.getRating(), book.getVolumeNumber(), amazonUrl);
	}

}
