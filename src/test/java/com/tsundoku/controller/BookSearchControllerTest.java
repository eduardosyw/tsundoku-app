package com.tsundoku.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.model.Language;
import com.tsundoku.service.BookSearchService;

@WebMvcTest(BookSearchController.class)
@WithMockUser
class BookSearchControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookSearchService bookSearchService;

	@Test
	void showsResultsWithTheDataUsedToFillTheForm() throws Exception {
		when(bookSearchService.search("duna")).thenReturn(List.of(new BookSearchResult("Duna", "Frank Herbert",
				"9788576573135", "https://capas.example/duna.jpg", 680, Language.PT)));

		mockMvc.perform(get("/books/search").param("q", "duna"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("data-title=\"Duna\""),
						containsString("data-author=\"Frank Herbert\""), containsString("data-isbn=\"9788576573135\""),
						containsString("data-cover-url=\"https://capas.example/duna.jpg\""),
						containsString("data-page-count=\"680\""), containsString("data-language=\"PT\""),
						not(containsString("<html")))));
	}

	@Test
	void showsMessageWhenNothingIsFound() throws Exception {
		when(bookSearchService.search("xyz")).thenReturn(List.of());

		mockMvc.perform(get("/books/search").param("q", "xyz"))
				.andExpect(content().string(containsString("Nenhum livro encontrado")));
	}

	@Test
	void showsMessageWhenTheSourceIsUnavailable() throws Exception {
		when(bookSearchService.search("duna")).thenThrow(new BookSearchException("fora do ar", null));

		mockMvc.perform(get("/books/search").param("q", "duna"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("A busca não respondeu")));
	}

}
