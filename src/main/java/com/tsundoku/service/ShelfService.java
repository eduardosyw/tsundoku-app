package com.tsundoku.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class ShelfService {

	private final BookRepository bookRepository;

	public ShelfService(BookRepository bookRepository) {
		this.bookRepository = bookRepository;
	}

	/** Uma seção por idioma, na ordem do enum. Sem status, traz todos os livros; idiomas sem livros não aparecem. */
	public List<ShelfSection> findSections(ReadingStatus status) {
		Map<Language, List<Book>> booksByLanguage = bookRepository.findForShelf(status).stream()
				.collect(Collectors.groupingBy(Book::getLanguage, () -> new EnumMap<>(Language.class),
						Collectors.toList()));
		return booksByLanguage.entrySet().stream()
				.map(entry -> new ShelfSection(entry.getKey(), entry.getValue().size(), toEntries(entry.getValue())))
				.toList();
	}

	/** Junta os volumes de uma mesma série em um só item, sem mudar a ordem que veio do banco. */
	private List<ShelfEntry> toEntries(List<Book> books) {
		List<ShelfEntry> entries = new ArrayList<>();
		Map<Long, ShelfEntry> seriesEntries = new HashMap<>();
		for (Book book : books) {
			BookCard card = BookCard.from(book, AmazonLinkBuilder.build(book));
			Series series = book.getSeries();
			if (series == null) {
				entries.add(ShelfEntry.ofBook(card));
				continue;
			}
			ShelfEntry entry = seriesEntries.get(series.getId());
			if (entry == null) {
				entry = ShelfEntry.ofSeries(series);
				seriesEntries.put(series.getId(), entry);
				entries.add(entry);
			}
			entry.books().add(card);
		}
		return entries;
	}

}
