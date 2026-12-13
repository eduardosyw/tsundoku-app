package com.tsundoku.controller;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.dto.Backup;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BackupService;

@WebMvcTest(BackupController.class)
@WithMockUser
class BackupControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BackupService backupService;

	@Test
	void downloadsAJsonFileWithReadableValues() throws Exception {
		Instant now = Instant.parse("2026-12-13T22:00:00Z");
		when(backupService.create()).thenReturn(new Backup(now, List.of(new Backup.SeriesData("Duna", null)),
				List.of(new Backup.BookData("Messias de Duna", "Frank Herbert", null, null, 272, Language.PT, "Ficção Científica",
						ReadingStatus.LIDO, null, Year.of(2026), LocalDate.of(2026, 3, 1), true, null, null, "Duna", new BigDecimal("2"), now))));

		mockMvc.perform(get("/backup"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Disposition", matchesPattern("attachment; filename=\"tsundoku-\\d{4}-\\d{2}-\\d{2}\\.json\"")))
				.andExpect(jsonPath("$.exportedAt").value("2026-12-13T22:00:00Z"))
				.andExpect(jsonPath("$.series[0].name").value("Duna"))
				.andExpect(jsonPath("$.books[0].genre").value("Ficção Científica"))
				.andExpect(jsonPath("$.books[0].status").value("LIDO"))
				.andExpect(jsonPath("$.books[0].finishedYear").value(2026))
				.andExpect(jsonPath("$.books[0].finishedOn").value("2026-03-01"));
	}

}
