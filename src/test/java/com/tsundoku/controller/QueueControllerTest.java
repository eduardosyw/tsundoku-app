package com.tsundoku.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.dto.BookCard;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.QueueMove;
import com.tsundoku.service.QueueService;

@WebMvcTest(QueueController.class)
@WithMockUser
class QueueControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private QueueService queueService;

	@Test
	void showsTheBooksNumberedAndOnlyTheMovesThatMakeSense() throws Exception {
		when(queueService.findQueue()).thenReturn(List.of(card(1L, "Duna"), card(2L, "Emma")));

		String html = mockMvc.perform(get("/queue")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

		assertThat(html).containsSubsequence(">1</span>", "Duna", ">2</span>", "Emma")
				.contains("hx-post=\"/queue/2/move?to=UP\"")
				.containsPattern("id=\"up-1\"[^>]* disabled=")
				.containsPattern("id=\"down-2\"[^>]* disabled=")
				.doesNotContainPattern("id=\"down-1\"[^>]* disabled=");
	}

	@Test
	void showsThatTheEmptyQueueIsOptional() throws Exception {
		mockMvc.perform(get("/queue")).andExpect(content().string(containsString("Ela é opcional")));
	}

	@Test
	void moveAndRemoveReturnOnlyTheList() throws Exception {
		mockMvc.perform(post("/queue/2/move").with(csrf()).param("to", "TOP"))
				.andExpect(content().string(allOf(containsString("id=\"queue\""), not(containsString("<html")))));
		mockMvc.perform(post("/queue/1/remove").with(csrf()))
				.andExpect(content().string(allOf(containsString("id=\"queue\""), not(containsString("<html")))));

		verify(queueService).move(2L, QueueMove.TOP);
		verify(queueService).remove(1L);
	}

	private BookCard card(Long id, String title) {
		return new BookCard(id, title, "Autor", null, Language.PT, ReadingStatus.QUERO_LER, null, null, null, true, null, true,
				"https://www.amazon.com.br/s?k=" + title);
	}

}
