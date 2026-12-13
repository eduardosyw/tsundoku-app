package com.tsundoku.controller;

import java.util.List;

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
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BookService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.SeriesService;
import com.tsundoku.service.ShelfService;

import jakarta.validation.Valid;

@Controller
public class BookController {

	private static final String FORM_VIEW = "books/form";

	private final BookService bookService;

	private final SeriesService seriesService;

	private final ShelfService shelfService;

	public BookController(BookService bookService, SeriesService seriesService, ShelfService shelfService) {
		this.bookService = bookService;
		this.seriesService = seriesService;
		this.shelfService = shelfService;
	}

	/** Séries sugeridas no campo "Série" do formulário. */
	@ModelAttribute("seriesNames")
	List<String> seriesNames() {
		return seriesService.findNames();
	}

	@GetMapping("/")
	public String list(@RequestParam(name = "status", required = false) ReadingStatus status, Model model) {
		model.addAttribute("shelf", shelfService.findSections(status));
		model.addAttribute("selectedStatus", status);
		return "books/list";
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
		try {
			bookService.create(form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return FORM_VIEW;
		}
		redirect.addFlashAttribute("message", "Livro adicionado.");
		return "redirect:/";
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
		try {
			bookService.update(id, form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return FORM_VIEW;
		}
		redirect.addFlashAttribute("message", "Alterações salvas.");
		return "redirect:/";
	}

	@PostMapping("/books/{id}/delete")
	public String delete(@PathVariable("id") Long id, RedirectAttributes redirect) {
		bookService.delete(id);
		redirect.addFlashAttribute("message", "Livro excluído.");
		return "redirect:/";
	}

}
