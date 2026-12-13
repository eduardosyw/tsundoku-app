package com.tsundoku.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.SeriesEditForm;
import com.tsundoku.model.Language;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.SeriesNotFoundException;
import com.tsundoku.service.SeriesService;

@WebMvcTest(SeriesController.class)
@WithMockUser
class SeriesControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SeriesService seriesService;

	@MockitoBean
	private BookSearchService bookSearchService;

	@Test
	void newSeriesAcceptsDataFromTheImport() throws Exception {
		mockMvc.perform(get("/series/new").param("name", "mistborn").param("author", "").param("language", "EN")
				.param("volumeCount", "4"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("value=\"mistborn\""),
						containsString("value=\"EN\" selected"), not(containsString("Informe o nome")))));

		verify(seriesService, times(4)).addVolume(any());
	}

	@Test
	void createSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/series").with(csrf()).param("name", "Duna").param("language", "PT")
				.param("volumes[0].title", "Duna").param("volumes[0].volumeNumber", "1"))
				.andExpect(redirectedUrl("/books"));

		verify(bookSearchService).fillMissingCovers(any());
		verify(seriesService).create(any());
	}

	@Test
	void createShowsErrorsOfTheSeriesAndOfEachVolume() throws Exception {
		mockMvc.perform(post("/series").with(csrf()).param("name", " ").param("volumes[0].title", "Duna")
				.param("volumes[1].title", "").param("volumes[1].volumeNumber", "1.25"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("seriesForm", "name", "volumes[1].title",
						"volumes[1].volumeNumber"))
				.andExpect(content().string(allOf(containsString("Informe o nome da série"),
						containsString("Informe o título"))));

		verify(seriesService, never()).create(any());
	}

	@Test
	void createRequiresAtLeastOneVolume() throws Exception {
		mockMvc.perform(post("/series").with(csrf()).param("name", "Duna"))
				.andExpect(content().string(containsString("Adicione pelo menos um volume")));
	}

	@Test
	void createShowsConflictOnTheVolumeField() throws Exception {
		doThrow(new FieldConflictException("volumes[0].isbn", "Já existe um livro com este ISBN")).when(seriesService)
				.create(any());

		mockMvc.perform(post("/series").with(csrf()).param("name", "Duna").param("volumes[0].title", "Duna")
				.param("volumes[0].isbn", "9788576573135"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já existe um livro com este ISBN")));
	}

	@Test
	void removeVolumeRowKeepsTheOthersAndReturnsOnlyTheFragment() throws Exception {
		mockMvc.perform(post("/series/new/volumes/0/remove").with(csrf()).param("volumes[0].title", "Primeiro")
				.param("volumes[1].title", "Segundo"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("name=\"volumes[0].title\" value=\"Segundo\""),
						not(containsString("Primeiro")), not(containsString("<html")))));
	}

	@Test
	void editFillsForm() throws Exception {
		SeriesEditForm form = new SeriesEditForm();
		form.setName("Duna");
		form.setCoverUrl("https://capas.example/duna.jpg");
		when(seriesService.findEditForm(1L)).thenReturn(form);

		mockMvc.perform(get("/series/1/edit"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("action=\"/series/1\""), containsString("value=\"Duna\""),
						containsString("value=\"https://capas.example/duna.jpg\""), containsString("/js/cover-preview.js"))));
	}

	@Test
	void updateSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/series/1").with(csrf()).param("name", " Duna ").param("coverUrl", ""))
				.andExpect(redirectedUrl("/books"));

		verify(seriesService).update(eq(1L), argThat(form -> form.getName().equals("Duna") && form.getCoverUrl() == null));
	}

	@Test
	void updateShowsErrorsAndKeepsTheAddress() throws Exception {
		mockMvc.perform(post("/series/1").with(csrf()).param("name", " ").param("coverUrl", "capa.jpg"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("seriesEditForm", "name", "coverUrl"))
				.andExpect(content().string(containsString("action=\"/series/1\"")));

		verify(seriesService, never()).update(any(), any());
	}

	@Test
	void updateShowsRepeatedNameOnField() throws Exception {
		doThrow(new FieldConflictException("name", "Já existe uma série chamada “Duna”")).when(seriesService)
				.update(any(), any());

		mockMvc.perform(post("/series/1").with(csrf()).param("name", "duna"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já existe uma série chamada “Duna”")));
	}

	@Test
	void editOfMissingSeriesReturnsNotFoundPage() throws Exception {
		when(seriesService.findEditForm(99L)).thenThrow(new SeriesNotFoundException(99L));

		mockMvc.perform(get("/series/99/edit")).andExpect(status().isNotFound());
	}

	@Test
	void newVolumeFillsTheBookForm() throws Exception {
		BookForm form = new BookForm();
		form.setSeriesName("Duna");
		form.setVolumeNumber(new BigDecimal("3"));
		when(seriesService.newVolume(1L, Language.PT)).thenReturn(form);

		mockMvc.perform(get("/series/1/volumes/new").param("language", "PT"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("action=\"/books\""), containsString("value=\"Duna\""),
						containsString("value=\"3\""))));
	}

	@Test
	void newVolumeOfMissingSeriesReturnsNotFoundPage() throws Exception {
		when(seriesService.newVolume(99L, Language.PT)).thenThrow(new SeriesNotFoundException(99L));

		mockMvc.perform(get("/series/99/volumes/new").param("language", "PT")).andExpect(status().isNotFound());
	}

}
