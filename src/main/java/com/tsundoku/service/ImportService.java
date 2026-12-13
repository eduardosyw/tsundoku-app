package com.tsundoku.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.dto.ImportForm;
import com.tsundoku.dto.ImportItem;
import com.tsundoku.dto.ImportSeries;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.service.BookListParser.Entry;

@Service
@Transactional(readOnly = true)
public class ImportService {

	private final BookRepository bookRepository;

	private final BookService bookService;

	private final SeriesService seriesService;

	public ImportService(BookRepository bookRepository, BookService bookService, SeriesService seriesService) {
		this.bookRepository = bookRepository;
		this.bookService = bookService;
		this.seriesService = seriesService;
	}

	/**
	 * Monta a prévia da lista, sem salvar nada. Livros repetidos vêm desmarcados e com um aviso.
	 * @param language idioma das linhas que vierem antes do primeiro cabeçalho
	 */
	public ImportForm preview(String text, Language language) {
		List<Book> shelf = bookRepository.findForShelf(null);
		List<String> seriesNames = seriesService.findNames();
		ImportForm form = new ImportForm();
		for (Entry entry : BookListParser.parse(text, language)) {
			if (entry.isSeries()) {
				form.getSeries().add(toSeries(entry, seriesNames));
				continue;
			}
			ImportItem item = new ImportItem();
			item.setLine(entry.line());
			item.setBook(toBook(entry));
			markIfRepeated(item, shelf, form.getItems());
			form.getItems().add(item);
		}
		return form;
	}

	/** Completa o livro com a edição encontrada e confere de novo se ele já está na estante, agora também pelo ISBN. */
	public void applySuggestion(ImportItem item, BookSearchResult suggestion) {
		BookForm book = item.getBook();
		book.setTitle(suggestion.title());
		if (suggestion.author() != null) {
			book.setAuthor(suggestion.author());
		}
		book.setIsbn(suggestion.isbn());
		book.setCoverUrl(suggestion.coverUrl());
		book.setPageCount(suggestion.pageCount());
		markIfRepeated(item, bookRepository.findForShelf(null), List.of());
	}

	/** Descarta a sugestão: o livro volta a ser o que estava escrito na lista, no idioma escolhido na prévia. */
	public void restoreOriginal(ImportItem item) {
		item.setBook(toBook(BookListParser.parseLine(item.getLine(), item.getBook().getLanguage())));
		markIfRepeated(item, bookRepository.findForShelf(null), List.of());
	}

	/**
	 * Salva os livros marcados como "Quero ler", em uma única transação: se um deles falhar, nenhum é salvo.
	 * @return quantidade de livros salvos
	 */
	@Transactional
	public int save(ImportForm form) {
		int saved = 0;
		for (int i = 0; i < form.getItems().size(); i++) {
			ImportItem item = form.getItems().get(i);
			if (!item.isSelected()) {
				continue;
			}
			try {
				bookService.create(item.getBook());
			}
			catch (FieldConflictException ex) {
				throw ex.nestedIn("items[" + i + "].book");
			}
			saved++;
		}
		return saved;
	}

	private BookForm toBook(Entry entry) {
		BookForm book = new BookForm();
		book.setTitle(entry.title());
		book.setAuthor(entry.author());
		book.setLanguage(entry.language());
		return book;
	}

	private ImportSeries toSeries(Entry entry, List<String> seriesNames) {
		ImportSeries series = new ImportSeries();
		series.setName(entry.title());
		series.setAuthor(entry.author());
		series.setLanguage(entry.language());
		series.setVolumeCount(entry.volumeCount());
		series.setOnShelf(seriesNames.stream().anyMatch(name -> Titles.areSame(name, entry.title())));
		return series;
	}

	/** Desmarca o livro repetido. O mesmo título em outro idioma não conta, mas o mesmo ISBN sempre conta. */
	private void markIfRepeated(ImportItem item, List<Book> shelf, List<ImportItem> previousItems) {
		BookForm book = item.getBook();
		item.setNotice(null);
		shelf.stream()
				.filter(other -> (other.getLanguage() == book.getLanguage()
						&& Titles.areSame(other.getTitle(), book.getTitle()))
						|| (book.getIsbn() != null && book.getIsbn().equals(other.getIsbn())))
				.findFirst()
				.ifPresentOrElse(
						other -> uncheck(item, "Já está na estante: “" + other.getTitle() + "” ("
								+ other.getStatus().getLabel() + ")."),
						() -> {
							if (previousItems.stream().map(ImportItem::getBook)
									.anyMatch(other -> other.getLanguage() == book.getLanguage()
											&& Titles.areSame(other.getTitle(), book.getTitle()))) {
								uncheck(item, "Repetido na lista.");
							}
						});
	}

	private void uncheck(ImportItem item, String notice) {
		item.setSelected(false);
		item.setNotice(notice);
	}

}
