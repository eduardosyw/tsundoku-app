package com.tsundoku.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.BookForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class BookService {

	private static final Sort BY_TITLE = Sort.by("title");

	private final BookRepository repository;

	public BookService(BookRepository repository) {
		this.repository = repository;
	}

	/** Agrupa os livros por idioma, na ordem do enum. Sem status, traz todos; idiomas sem livros não aparecem. */
	public Map<Language, List<BookCard>> findShelf(ReadingStatus status) {
		List<Book> books = status == null ? repository.findAll(BY_TITLE) : repository.findByStatus(status, BY_TITLE);
		return books.stream()
				.map(book -> BookCard.from(book, AmazonLinkBuilder.build(book)))
				.collect(Collectors.groupingBy(BookCard::language, () -> new EnumMap<>(Language.class),
						Collectors.toList()));
	}

	public Book findById(Long id) {
		return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
	}

	@Transactional
	public Book create(BookForm form) {
		String isbn = normalizeIsbn(form.getIsbn());
		if (isbn != null && repository.existsByIsbn(isbn)) {
			throw new DuplicateIsbnException(isbn);
		}
		Book book = new Book();
		copyToBook(form, isbn, book);
		return repository.save(book);
	}

	@Transactional
	public Book update(Long id, BookForm form) {
		Book book = findById(id);
		String isbn = normalizeIsbn(form.getIsbn());
		if (isbn != null && repository.existsByIsbnAndIdNot(isbn, id)) {
			throw new DuplicateIsbnException(isbn);
		}
		copyToBook(form, isbn, book);
		return book;
	}

	@Transactional
	public void delete(Long id) {
		repository.delete(findById(id));
	}

	private void copyToBook(BookForm form, String isbn, Book book) {
		book.setTitle(form.getTitle());
		book.setAuthor(form.getAuthor());
		book.setIsbn(isbn);
		book.setCoverUrl(form.getCoverUrl());
		book.setPageCount(form.getPageCount());
		book.setLanguage(form.getLanguage());
		book.setGenre(form.getGenre());
		book.setStatus(form.getStatus());
		book.setRating(form.getRating());
		book.setFinishedOn(form.getFinishedOn());
	}

	/** Guarda só dígitos (e o X final do ISBN-10), para "978-85-..." e "97885..." serem o mesmo livro. */
	private String normalizeIsbn(String isbn) {
		if (isbn == null || isbn.isBlank()) {
			return null;
		}
		return isbn.replaceAll("[\\s-]", "").toUpperCase();
	}

}
