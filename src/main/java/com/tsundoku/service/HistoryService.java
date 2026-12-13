package com.tsundoku.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.HistoryYear;
import com.tsundoku.model.Book;
import com.tsundoku.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class HistoryService {

	private final BookRepository bookRepository;

	public HistoryService(BookRepository bookRepository) {
		this.bookRepository = bookRepository;
	}

	/** Livros lidos agrupados por ano, na ordem que vem do banco: do mais recente ao mais antigo, sem data no final. */
	public List<HistoryYear> findYears() {
		Map<Integer, List<BookCard>> booksByYear = new LinkedHashMap<>();
		for (Book book : bookRepository.findFinished()) {
			Integer year = book.getFinishedOn() == null ? null : book.getFinishedOn().getYear();
			booksByYear.computeIfAbsent(year, key -> new ArrayList<>())
					.add(BookCard.from(book, AmazonLinkBuilder.build(book)));
		}
		return booksByYear.entrySet().stream()
				.map(entry -> new HistoryYear(entry.getKey(), entry.getValue()))
				.toList();
	}

}
