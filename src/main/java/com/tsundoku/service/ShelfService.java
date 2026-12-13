package com.tsundoku.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.DrawnBook;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfFilter;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class ShelfService {

	/** O volume em leitura vem antes; depois, o de menor número. Volumes sem número ficam por último. */
	private static final Comparator<Book> NEXT_TO_READ = Comparator
			.comparing((Book book) -> book.getStatus() != ReadingStatus.LENDO)
			.thenComparing(Book::getVolumeNumber, Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(Book::getTitle);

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
		Map<SeriesKey, Book> nextBooks = findNextBooks();
		return booksByLanguage.entrySet().stream()
				.map(entry -> new ShelfSection(entry.getKey(), entry.getValue().size(),
						toEntries(entry.getValue(), nextBooks)))
				.toList();
	}

	/**
	 * Sorteia um livro em "Quero ler" entre os que passam nos filtros. Uma série conta como um item só e entra com o
	 * próximo volume; assim, ela não é sorteada fora de ordem nem tem mais chance por ter muitos volumes.
	 * @param exceptId livro do sorteio anterior, para não repetir; pode ser nulo
	 */
	public Optional<DrawnBook> draw(ShelfFilter filter, Long exceptId) {
		List<ShelfEntry> candidates = findSections(filter.withStatus(ReadingStatus.QUERO_LER)).stream()
				.flatMap(section -> section.entries().stream())
				.filter(entry -> canBeDrawn(entry.bookToRead()))
				.toList();
		boolean hasOthers = candidates.size() > 1;
		if (hasOthers) {
			candidates = candidates.stream().filter(entry -> !entry.bookToRead().id().equals(exceptId)).toList();
		}
		if (candidates.isEmpty()) {
			return Optional.empty();
		}
		ShelfEntry chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
		return Optional.of(new DrawnBook(chosen.bookToRead(), chosen.seriesName(), hasOthers));
	}

	/** Fica de fora o que ainda não dá para ler e a série que já tem um volume em leitura. */
	private boolean canBeDrawn(BookCard book) {
		return book.status() == ReadingStatus.QUERO_LER && !book.isAwaitingRelease();
	}

	/** Não usa os filtros da tela: na aba "Lido", a série ainda precisa mostrar o volume que falta. */
	private Map<SeriesKey, Book> findNextBooks() {
		return bookRepository.findBySeriesNotNullAndStatusIn(List.of(ReadingStatus.LENDO, ReadingStatus.QUERO_LER)).stream()
				.collect(Collectors.toMap(SeriesKey::of, Function.identity(), BinaryOperator.minBy(NEXT_TO_READ)));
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
	private List<ShelfEntry> toEntries(List<Book> books, Map<SeriesKey, Book> nextBooks) {
		List<ShelfEntry> entries = new ArrayList<>();
		Map<Long, ShelfEntry> seriesEntries = new HashMap<>();
		for (Book book : books) {
			BookCard card = toCard(book);
			Series series = book.getSeries();
			if (series == null) {
				entries.add(ShelfEntry.ofBook(card));
				continue;
			}
			ShelfEntry entry = seriesEntries.get(series.getId());
			if (entry == null) {
				Book next = nextBooks.get(SeriesKey.of(book));
				entry = ShelfEntry.ofSeries(series, next == null ? null : toCard(next));
				seriesEntries.put(series.getId(), entry);
				entries.add(entry);
			}
			entry.books().add(card);
		}
		return entries;
	}

	private BookCard toCard(Book book) {
		return BookCard.from(book, AmazonLinkBuilder.build(book));
	}

	/** A mesma série pode ter volumes em português e em inglês, e cada idioma segue a sua própria ordem. */
	private record SeriesKey(Long seriesId, Language language) {

		static SeriesKey of(Book book) {
			return new SeriesKey(book.getSeries().getId(), book.getLanguage());
		}

	}

}
