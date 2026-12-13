package com.tsundoku.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BookNotFoundException;
import com.tsundoku.service.BookService;
import com.tsundoku.service.DuplicateIsbnException;

@WebMvcTest(BookController.class)
class BookControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookService bookService;

	@Test
	void listShowsBooks() throws Exception {
		when(bookService.findAll()).thenReturn(List.of(book()));

		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Dom Casmurro")))
				.andExpect(content().string(containsString("Quero ler")));
	}

	@Test
	void listShowsEmptyState() throws Exception {
		when(bookService.findAll()).thenReturn(List.of());

		mockMvc.perform(get("/")).andExpect(content().string(containsString("Sua estante está vazia")));
	}

	@Test
	void createSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/books").param("title", "Dom Casmurro").param("language", "PT").param("status", "LIDO"))
				.andExpect(redirectedUrl("/"));

		verify(bookService).create(any());
	}

	@Test
	void createReturnsFormWithErrorsWhenInvalid() throws Exception {
		mockMvc.perform(post("/books").param("title", "  ").param("isbn", "123").param("pageCount", "abc")
				.param("coverUrl", "javascript:alert(1)").param("rating", "6"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("bookForm", "title", "isbn", "pageCount", "coverUrl", "rating"))
				.andExpect(content().string(containsString("Informe o título")))
				.andExpect(content().string(containsString("Informe um número inteiro")));

		verify(bookService, never()).create(any());
	}

	@Test
	void createShowsDuplicateIsbnOnField() throws Exception {
		when(bookService.create(any())).thenThrow(new DuplicateIsbnException("9788535914849"));

		mockMvc.perform(post("/books").param("title", "1984").param("isbn", "978-85-359-1484-9"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já existe um livro com este ISBN")));
	}

	@Test
	void editFillsForm() throws Exception {
		when(bookService.findById(1L)).thenReturn(book());

		mockMvc.perform(get("/books/1/edit"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("action=\"/books/1\"")))
				.andExpect(content().string(containsString("value=\"Dom Casmurro\"")));
	}

	@Test
	void updateSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/books/1").param("title", "Dom Casmurro")).andExpect(redirectedUrl("/"));

		verify(bookService).update(eq(1L), any());
	}

	@Test
	void missingBookReturnsNotFoundPage() throws Exception {
		when(bookService.findById(99L)).thenThrow(new BookNotFoundException(99L));

		mockMvc.perform(get("/books/99/edit"))
				.andExpect(status().isNotFound())
				.andExpect(content().string(containsString("Não encontrado")));
	}

	private Book book() {
		Book book = new Book();
		book.setTitle("Dom Casmurro");
		book.setLanguage(Language.PT);
		book.setStatus(ReadingStatus.QUERO_LER);
		return book;
	}

}
