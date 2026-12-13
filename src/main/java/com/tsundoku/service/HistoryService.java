package com.tsundoku.service;

import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.History;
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

	/** Livros lidos agrupados por ano, na ordem que vem do banco: do mais recente ao mais antigo, sem ano no final. */
	public History findHistory() {
		Map<Year, List<BookCard>> booksByYear = new LinkedHashMap<>();
		for (Book book : bookRepository.findFinished()) {
			booksByYear.computeIfAbsent(book.getFinishedYear(), key -> new ArrayList<>())
					.add(BookCard.from(book, AmazonLinkBuilder.build(book)));
		}
		return new History(Year.now(), booksByYear.entrySet().stream()
				.map(entry -> new HistoryYear(entry.getKey(), entry.getValue()))
				.toList());
	}

}
