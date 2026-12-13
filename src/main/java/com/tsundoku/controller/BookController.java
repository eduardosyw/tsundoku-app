package com.tsundoku.controller;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.FinishReadingForm;
import com.tsundoku.dto.ShelfFilter;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.BookService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.QueueService;
import com.tsundoku.service.SeriesService;
import com.tsundoku.service.ShelfService;

import jakarta.validation.Valid;

@Controller
public class BookController {

	private static final String FORM_VIEW = "books/form";

	/** Estante e janela de conclusão, sem o resto da página: é o que o HTMX troca na tela. */
	private static final String SHELF_UPDATE_VIEW = "books/shelf-update";

	private final BookService bookService;

	private final SeriesService seriesService;

	private final ShelfService shelfService;

	private final BookSearchService bookSearchService;

	private final QueueService queueService;

	public BookController(BookService bookService, SeriesService seriesService, ShelfService shelfService,
			BookSearchService bookSearchService, QueueService queueService) {
		this.bookService = bookService;
		this.seriesService = seriesService;
		this.shelfService = shelfService;
		this.bookSearchService = bookSearchService;
		this.queueService = queueService;
	}

	/** Séries sugeridas no campo "Série" do formulário. */
	@ModelAttribute("seriesNames")
	List<String> seriesNames() {
		return seriesService.findNames();
	}

	/** O site abre na lista de desejos. As outras abas usam o mesmo endereço com ?status=. */
	@GetMapping("/")
	public String list(@ModelAttribute("filter") ShelfFilter filter, Model model) {
		return showShelf(model, filter.status() == null ? filter.withStatus(ReadingStatus.QUERO_LER) : filter);
	}

	@GetMapping("/books")
	public String listAll(@ModelAttribute("filter") ShelfFilter filter, Model model) {
		return showShelf(model, filter.withStatus(null));
	}

	/** Janela com um livro sorteado entre os que a estante está mostrando. */
	@GetMapping("/books/draw")
	public String draw(@ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "except", required = false) Long exceptId, Model model) {
		model.addAttribute("drawn", shelfService.draw(filter, exceptId).orElse(null));
		return "books/draw";
	}

	@GetMapping("/books/new")
	public String newBook(Model model) {
		model.addAttribute("bookForm", new BookForm());
		return FORM_VIEW;
	}

	@PostMapping("/books")
	public String create(@Valid @ModelAttribute("bookForm") BookForm form, BindingResult result,
			RedirectAttributes redirect) {
		if (result.hasErrors()) {
			return FORM_VIEW;
		}
		bookSearchService.fillMissingCovers(List.of(form));
		try {
			bookService.create(form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return FORM_VIEW;
		}
		redirect.addFlashAttribute("message", "Livro adicionado.");
		return redirectToShelf(form.getStatus(), redirect);
	}

	@GetMapping("/books/{id}/edit")
	public String edit(@PathVariable("id") Long id, Model model) {
		model.addAttribute("bookForm", bookService.findForm(id));
		model.addAttribute("bookId", id);
		return FORM_VIEW;
	}

	@PostMapping("/books/{id}")
	public String update(@PathVariable("id") Long id, @Valid @ModelAttribute("bookForm") BookForm form,
			BindingResult result, Model model, RedirectAttributes redirect) {
		model.addAttribute("bookId", id);
		if (result.hasErrors()) {
			return FORM_VIEW;
		}
		bookSearchService.fillMissingCovers(List.of(form));
		try {
			bookService.update(id, form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return FORM_VIEW;
		}
		redirect.addFlashAttribute("message", "Alterações salvas.");
		return redirectToShelf(form.getStatus(), redirect);
	}

	/**
	 * Troca rápida de status na estante.
	 * @param filter aba e filtros que estavam na tela, para a estante voltar igual
	 * @param openSeries séries que estavam abertas na tela, para continuarem abertas
	 */
	@PostMapping("/books/{id}/status")
	public String updateStatus(@PathVariable("id") Long id, @RequestParam("newStatus") ReadingStatus newStatus,
			@ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "openSeries", defaultValue = "") Set<String> openSeries, Model model) {
		bookService.updateStatus(id, newStatus);
		if (newStatus == ReadingStatus.LIDO) {
			BookForm book = bookService.findForm(id);
			model.addAttribute("finishForm", FinishReadingForm.from(book));
			addFinishedBook(model, id, book);
		}
		addShelf(model, filter, openSeries);
		return SHELF_UPDATE_VIEW;
	}

	@PostMapping("/books/{id}/finish")
	public String finish(@PathVariable("id") Long id, @Valid @ModelAttribute("finishForm") FinishReadingForm form,
			BindingResult result, @ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "openSeries", defaultValue = "") Set<String> openSeries, Model model) {
		if (result.hasErrors()) {
			addFinishedBook(model, id, bookService.findForm(id));
		}
		else {
			bookService.finish(id, form);
		}
		addShelf(model, filter, openSeries);
		return SHELF_UPDATE_VIEW;
	}

	@PostMapping("/books/{id}/delete")
	public String delete(@PathVariable("id") Long id, @ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "openSeries", defaultValue = "") Set<String> openSeries, Model model) {
		bookService.delete(id);
		addShelf(model, filter, openSeries);
		return SHELF_UPDATE_VIEW;
	}

	/** @param queued se o livro deve entrar na fila de leitura ou sair dela */
	@PostMapping("/books/{id}/queue")
	public String updateQueue(@PathVariable("id") Long id, @RequestParam("queued") boolean queued,
			@ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "openSeries", defaultValue = "") Set<String> openSeries, Model model) {
		if (queued) {
			queueService.add(id);
		}
		else {
			queueService.remove(id);
		}
		addShelf(model, filter, openSeries);
		return SHELF_UPDATE_VIEW;
	}

	/** @param volumeLanguage tem outro nome para não se confundir com o filtro de idioma, que vem na mesma requisição */
	@PostMapping("/series/{id}/queue")
	public String addSeriesToQueue(@PathVariable("id") Long id, @RequestParam("volumeLanguage") Language volumeLanguage,
			@ModelAttribute("filter") ShelfFilter filter,
			@RequestParam(name = "openSeries", defaultValue = "") Set<String> openSeries, Model model) {
		queueService.addSeries(id, volumeLanguage);
		addShelf(model, filter, openSeries);
		return SHELF_UPDATE_VIEW;
	}

	/** Volta para a aba em que o livro está, para ele não sumir da tela depois de salvo. */
	private String redirectToShelf(ReadingStatus status, RedirectAttributes redirect) {
		redirect.addAttribute("status", status);
		return "redirect:/";
	}

	private String showShelf(Model model, ShelfFilter filter) {
		addShelf(model, filter, Set.of());
		model.addAttribute("genres", shelfService.findGenres());
		return "books/list";
	}

	private void addShelf(Model model, ShelfFilter filter, Set<String> openSeries) {
		model.addAttribute("shelf", shelfService.findSections(filter));
		model.addAttribute("filter", filter);
		model.addAttribute("openSeries", openSeries);
	}

	/** Com estes atributos no modelo, a janela de conclusão aparece aberta para o livro. */
	private void addFinishedBook(Model model, Long id, BookForm book) {
		model.addAttribute("finishedBookId", id);
		model.addAttribute("finishedBookTitle", book.getTitle());
	}

}
