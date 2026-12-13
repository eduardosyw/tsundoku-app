package com.tsundoku.controller;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tsundoku.dto.BookForm;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BookService;
import com.tsundoku.service.DuplicateIsbnException;

import jakarta.validation.Valid;

@Controller
public class BookController {

	private static final String FORM_VIEW = "books/form";

	private final BookService bookService;

	public BookController(BookService bookService) {
		this.bookService = bookService;
	}

	/** Remove espaços nas pontas e trata campo vazio como null. */
	@InitBinder
	void trimStrings(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@ModelAttribute("languages")
	Language[] languages() {
		return Language.values();
	}

	@ModelAttribute("statuses")
	ReadingStatus[] statuses() {
		return ReadingStatus.values();
	}

	@GetMapping("/")
	public String list(@RequestParam(name = "status", required = false) ReadingStatus status, Model model) {
		model.addAttribute("shelf", bookService.findShelf(status));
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
		catch (DuplicateIsbnException ex) {
			return rejectDuplicateIsbn(result);
		}
		redirect.addFlashAttribute("message", "Livro adicionado.");
		return "redirect:/";
	}

	@GetMapping("/books/{id}/edit")
	public String edit(@PathVariable("id") Long id, Model model) {
		model.addAttribute("bookForm", BookForm.from(bookService.findById(id)));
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
		catch (DuplicateIsbnException ex) {
			return rejectDuplicateIsbn(result);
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

	private String rejectDuplicateIsbn(BindingResult result) {
		result.rejectValue("isbn", "duplicate", "Já existe um livro com este ISBN");
		return FORM_VIEW;
	}

}
