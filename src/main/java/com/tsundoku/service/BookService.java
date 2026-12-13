package com.tsundoku.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.FinishReadingForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@Service
@Transactional(readOnly = true)
public class BookService {

	private final BookRepository bookRepository;

	private final SeriesRepository seriesRepository;

	public BookService(BookRepository bookRepository, SeriesRepository seriesRepository) {
		this.bookRepository = bookRepository;
		this.seriesRepository = seriesRepository;
	}

	public BookForm findForm(Long id) {
		return BookForm.from(findById(id));
	}

	@Transactional
	public Book create(BookForm form) {
		Book book = new Book();
		copyToBook(form, book);
		return bookRepository.save(book);
	}

	@Transactional
	public Book update(Long id, BookForm form) {
		Book book = findById(id);
		Series previousSeries = book.getSeries();
		copyToBook(form, book);
		deleteIfEmpty(previousSeries);
		return book;
	}

	/** Troca só o status. Data e nota já registradas continuam no livro. */
	@Transactional
	public void updateStatus(Long id, ReadingStatus status) {
		findById(id).setStatus(status);
	}

	@Transactional
	public void finish(Long id, FinishReadingForm form) {
		Book book = findById(id);
		book.setStatus(ReadingStatus.LIDO);
		book.setFinishedOn(form.getFinishedOn());
		book.setRating(form.getRating());
	}

	@Transactional
	public void delete(Long id) {
		Book book = findById(id);
		bookRepository.delete(book);
		deleteIfEmpty(book.getSeries());
	}

	private Book findById(Long id) {
		return bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
	}

	private void copyToBook(BookForm form, Book book) {
		String isbn = normalizeIsbn(form.getIsbn());
		Series series = findOrCreateSeries(form.getSeriesName());
		checkIsbnIsFree(isbn, book);
		checkVolumeIsFree(series, form, book);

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
		book.setSeries(series, form.getVolumeNumber());
	}

	/** Guarda só dígitos (e o X final do ISBN-10), para "978-85-..." e "97885..." serem o mesmo livro. */
	private String normalizeIsbn(String isbn) {
		if (isbn == null || isbn.isBlank()) {
			return null;
		}
		return isbn.replaceAll("[\\s-]", "").toUpperCase();
	}

	private Series findOrCreateSeries(String name) {
		if (name == null) {
			return null;
		}
		return seriesRepository.findByNameIgnoreCase(name).orElseGet(() -> seriesRepository.save(new Series(name)));
	}

	private void checkIsbnIsFree(String isbn, Book book) {
		if (isbn == null) {
			return;
		}
		bookRepository.findByIsbn(isbn).filter(other -> other != book).ifPresent(other -> {
			throw new FieldConflictException("isbn", "Já existe um livro com este ISBN");
		});
	}

	private void checkVolumeIsFree(Series series, BookForm form, Book book) {
		if (series == null || form.getVolumeNumber() == null) {
			return;
		}
		bookRepository
				.findBySeriesIdAndLanguageAndVolumeNumber(series.getId(), form.getLanguage(), form.getVolumeNumber())
				.filter(other -> other != book)
				.ifPresent(other -> {
					throw new FieldConflictException("volumeNumber", "Este volume já é “" + other.getTitle() + "”");
				});
	}

	/** Uma série só existe enquanto tiver livros. */
	private void deleteIfEmpty(Series series) {
		if (series != null && !bookRepository.existsBySeriesId(series.getId())) {
			seriesRepository.delete(series);
		}
	}

}
