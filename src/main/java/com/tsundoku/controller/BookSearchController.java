package com.tsundoku.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.service.BookSearchService;

@Controller
public class BookSearchController {

	private final BookSearchService bookSearchService;

	public BookSearchController(BookSearchService bookSearchService) {
		this.bookSearchService = bookSearchService;
	}

	/** Só o trecho com os resultados, que o HTMX coloca acima do formulário do livro. */
	@GetMapping("/books/search")
	public String search(@RequestParam("q") String query, Model model) {
		try {
			model.addAttribute("results", bookSearchService.search(query));
		}
		catch (BookSearchException ex) {
			model.addAttribute("searchFailed", true);
		}
		return "books/search-results";
	}

}
