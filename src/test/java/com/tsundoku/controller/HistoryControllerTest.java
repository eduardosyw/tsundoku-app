package com.tsundoku.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.History;
import com.tsundoku.dto.HistoryYear;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.HistoryService;

@WebMvcTest(HistoryController.class)
@WithMockUser
class HistoryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private HistoryService historyService;

	@Test
	void showsBooksByYearAndUndatedOnes() throws Exception {
		when(historyService.findHistory()).thenReturn(new History(Year.of(2026), List.of(
				new HistoryYear(Year.of(2026), List.of(card("Duna", LocalDate.of(2026, 3, 1), 5))),
				new HistoryYear(null, List.of(card("1984", null, null))))));

		mockMvc.perform(get("/history"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString(">2026<"), containsString("01/03/2026"),
						containsString("Nota 5"), containsString("Sem ano"), containsString("1984"),
						containsString("livro lido em 2026"))));
	}

	@Test
	void showsEmptyState() throws Exception {
		when(historyService.findHistory()).thenReturn(new History(Year.of(2026), List.of()));

		mockMvc.perform(get("/history")).andExpect(content().string(containsString("Nenhum livro lido ainda")));
	}

	private BookCard card(String title, LocalDate finishedOn, Integer rating) {
		return new BookCard(1L, title, "Autor", null, Language.PT, ReadingStatus.LIDO, rating, finishedOn, null, true,
				null, false, "https://www.amazon.com.br/s?k=" + title);
	}

}
