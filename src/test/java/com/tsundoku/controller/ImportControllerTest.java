package com.tsundoku.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookSearchResult;
import com.tsundoku.dto.ImportForm;
import com.tsundoku.dto.ImportItem;
import com.tsundoku.dto.ImportSeries;
import com.tsundoku.model.Language;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.ImportService;

@WebMvcTest(ImportController.class)
@WithMockUser
class ImportControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ImportService importService;

	@MockitoBean
	private BookSearchService bookSearchService;

	@Test
	void suggestionReturnsOnlyTheRequestedLine() throws Exception {
		BookSearchResult found = new BookSearchResult("Duna", "Frank Herbert", null, null, 680, Language.PT);
		when(bookSearchService.suggest("duna", null, Language.PT)).thenReturn(Optional.of(found));

		mockMvc.perform(get("/import/items/3/suggestion").param("items[3].selected", "true")
				.param("items[3].book.title", "duna").param("items[3].book.language", "PT"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("name=\"items[3].book.title\""),
						not(containsString("items[0]")), not(containsString("data-pending")), not(containsString("<html")))));

		verify(importService).applySuggestion(any(), assertArg(result -> assertThat(result).isEqualTo(found)));
	}

	@Test
	void suggestionDiscardsThePreviousOneWhenNothingIsFound() throws Exception {
		when(bookSearchService.suggest(any(), any(), any())).thenReturn(Optional.empty());

		mockMvc.perform(get("/import/items/0/suggestion").param("items[0].book.title", "xyz")
				.param("items[0].book.isbn", "9788576573135"))
				.andExpect(content().string(allOf(containsString("encontrei este t"), not(containsString("9788576573135")))));
	}

	@Test
	void suggestionExplainsWhenTheSearchIsUnavailable() throws Exception {
		when(bookSearchService.suggest(any(), any(), any())).thenThrow(new BookSearchException("fora do ar", null));

		mockMvc.perform(get("/import/items/0/suggestion").param("items[0].book.title", "duna"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(">A busca não respondeu")));
	}

	@Test
	void previewShowsEditableBooksAndLinksToTheSeriesForm() throws Exception {
		ImportForm form = new ImportForm();
		form.getItems().add(item("os demônios", "Aviso do livro"));
		ImportSeries series = new ImportSeries();
		series.setName("mistborn");
		series.setLanguage(Language.PT);
		series.setVolumeCount(4);
		form.getSeries().add(series);
		when(importService.preview("os demônios", Language.PT)).thenReturn(form);

		mockMvc.perform(post("/import/preview").with(csrf()).param("text", "os demônios").param("language", "PT"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("name=\"items[0].book.title\" value=\"os dem&ocirc;nios\""),
						containsString("Aviso do livro"),
						containsString("/series/new?name=mistborn&amp;author=&amp;language=PT&amp;volumeCount=4"))));
	}

	@Test
	void previewKeepsTheTextWhenNothingIsRecognized() throws Exception {
		when(importService.preview("---", Language.EN)).thenReturn(new ImportForm());

		mockMvc.perform(post("/import/preview").with(csrf()).param("text", "---").param("language", "EN"))
				.andExpect(content().string(allOf(containsString("Não encontrei nenhum livro"), containsString(">---<"))));
	}

	@Test
	void previewRefusesListsThatAreTooLong() throws Exception {
		mockMvc.perform(post("/import/preview").with(csrf()).param("text", "Duna\n".repeat(501)).param("language", "PT"))
				.andExpect(content().string(containsString("no máximo 500 linhas")));

		verify(importService, never()).preview(any(), any());
	}

	@Test
	void saveIgnoresErrorsInUncheckedLines() throws Exception {
		when(importService.save(any())).thenReturn(1);

		mockMvc.perform(post("/import").with(csrf()).param("items[0].selected", "true").param("items[0].book.title", "Duna")
				.param("_items[1].selected", "on").param("items[1].selected", "false").param("items[1].book.title", ""))
				.andExpect(redirectedUrl("/"))
				.andExpect(flash().attribute("message", "1 livro importado."));
	}

	@Test
	void saveShowsTheErrorOnTheLine() throws Exception {
		mockMvc.perform(post("/import").with(csrf()).param("items[0].selected", "true").param("items[0].book.title", " "))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("importForm", "items[0].book.title"))
				.andExpect(content().string(containsString("Informe o título")));

		verify(importService, never()).save(any());
	}

	@Test
	void saveRequiresAtLeastOneCheckedBook() throws Exception {
		mockMvc.perform(post("/import").with(csrf()).param("items[0].selected", "false").param("items[0].book.title", "Duna"))
				.andExpect(content().string(containsString("Marque pelo menos um livro")));
	}

	@Test
	void saveShowsConflictsOnTheLine() throws Exception {
		when(importService.save(any())).thenThrow(new FieldConflictException("items[0].book.title", "Conflito no título"));

		mockMvc.perform(post("/import").with(csrf()).param("items[0].selected", "true").param("items[0].book.title", "Duna"))
				.andExpect(content().string(containsString("Conflito no título")));
	}

	@Test
	void saveAcceptsTheLongestListAllowed() throws Exception {
		when(importService.save(any())).thenReturn(500);
		MockHttpServletRequestBuilder request = post("/import").with(csrf());
		for (int i = 0; i < 500; i++) {
			request.param("items[" + i + "].selected", "true").param("items[" + i + "].book.title", "Livro " + i);
		}

		mockMvc.perform(request).andExpect(flash().attribute("message", "500 livros importados."));

		verify(importService).save(assertArg(form -> assertThat(form.getItems()).hasSize(500)));
	}

	@Test
	void menuLinksToTheImportPage() throws Exception {
		mockMvc.perform(get("/import")).andExpect(status().isOk())
				.andExpect(content().string(containsString("href=\"/import\"")));
	}

	private ImportItem item(String title, String notice) {
		ImportItem item = new ImportItem();
		item.setLine(title);
		item.setNotice(notice);
		item.getBook().setTitle(title);
		return item;
	}

}
