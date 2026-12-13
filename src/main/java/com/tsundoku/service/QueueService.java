package com.tsundoku.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.repository.BookRepository;

/**
 * Fila opcional com os próximos livros a ler. São poucos, então cada mudança carrega a fila inteira e numera de novo.
 * A saída ao começar a ler fica em {@link Book#setStatus}, para valer em qualquer tela que troque o status.
 */
@Service
@Transactional(readOnly = true)
public class QueueService {

	private final BookRepository bookRepository;

	public QueueService(BookRepository bookRepository) {
		this.bookRepository = bookRepository;
	}

	public List<BookCard> findQueue() {
		return loadQueue().stream().map(book -> BookCard.from(book, AmazonLinkBuilder.build(book))).toList();
	}

	@Transactional
	public void add(Long bookId) {
		append(List.of(findById(bookId)));
	}

	/** Põe no fim da fila, em ordem, os volumes que ainda faltam ler. */
	@Transactional
	public void addSeries(Long seriesId, Language language) {
		append(bookRepository.findBySeriesIdAndLanguageOrderByVolumeNumber(seriesId, language));
	}

	@Transactional
	public void remove(Long bookId) {
		findById(bookId).setQueuePosition(null);
	}

	/** Um livro que já saiu da fila, por outra aba do navegador, é ignorado. */
	@Transactional
	public void move(Long bookId, QueueMove move) {
		Book book = findById(bookId);
		List<Book> queue = loadQueue();
		int from = queue.indexOf(book);
		if (from < 0) {
			return;
		}
		int to = switch (move) {
			case TOP -> 0;
			case UP -> Math.max(from - 1, 0);
			case DOWN -> Math.min(from + 1, queue.size() - 1);
		};
		queue.add(to, queue.remove(from));
		renumber(queue);
	}

	/** Só entra quem está em "Quero ler" e ainda não está na fila. */
	private void append(List<Book> books) {
		List<Book> queue = loadQueue();
		books.stream()
				.filter(book -> book.getStatus() == ReadingStatus.QUERO_LER && !book.isQueued())
				.forEach(queue::add);
		renumber(queue);
	}

	private void renumber(List<Book> queue) {
		for (int i = 0; i < queue.size(); i++) {
			queue.get(i).setQueuePosition(i + 1);
		}
	}

	private List<Book> loadQueue() {
		return new ArrayList<>(bookRepository.findByQueuePositionNotNullOrderByQueuePosition());
	}

	private Book findById(Long id) {
		return bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
	}

}
