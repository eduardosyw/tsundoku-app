package com.tsundoku.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfFilter;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class ShelfService {

	private final BookRepository bookRepository;

	public ShelfService(BookRepository bookRepository) {
		this.bookRepository = bookRepository;
	}

	/** Gêneros já usados nos livros, para o filtro da estante. */
	public List<String> findGenres() {
		return bookRepository.findGenres();
	}

	/**
	 * Uma seção por idioma, na ordem do enum; idiomas sem livros não aparecem. Os filtros exatos ficam no banco. O
	 * texto é comparado aqui para ignorar acentos sem depender de uma extensão do PostgreSQL, e são poucos livros.
	 */
	public List<ShelfSection> findSections(ShelfFilter filter) {
		String genre = filter.isWithoutGenre() ? null : filter.genre();
		Map<Language, List<Book>> booksByLanguage = bookRepository
				.findForShelf(filter.status(), filter.language(), genre, filter.isWithoutGenre()).stream()
				.filter(book -> filter.q() == null || containsAllWords(book, filter.q()))
				.collect(Collectors.groupingBy(Book::getLanguage, () -> new EnumMap<>(Language.class),
						Collectors.toList()));
		return booksByLanguage.entrySet().stream()
				.map(entry -> new ShelfSection(entry.getKey(), entry.getValue().size(), toEntries(entry.getValue())))
				.toList();
	}

	/** As palavras podem estar em campos diferentes: "kings sanderson" acha o título pelo primeiro e o autor pelo segundo. */
	private boolean containsAllWords(Book book, String query) {
		String text = Stream.of(book.getTitle(), book.getAuthor(), book.getSeries() == null ? null : book.getSeries().getName())
				.filter(Objects::nonNull)
				.map(Titles::normalize)
				.collect(Collectors.joining(" "));
		return Stream.of(Titles.normalize(query).split(" ")).allMatch(text::contains);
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
