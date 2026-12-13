package com.tsundoku.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.dto.BookCard;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.DrawnBook;
import com.tsundoku.dto.FinishReadingForm;
import com.tsundoku.dto.ShelfEntry;
import com.tsundoku.dto.ShelfFilter;
import com.tsundoku.dto.ShelfSection;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.service.BookNotFoundException;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.BookService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.QueueService;
import com.tsundoku.service.SeriesService;
import com.tsundoku.service.ShelfService;

@WebMvcTest(BookController.class)
@WithMockUser
class BookControllerTest {

	private static final ShelfFilter ALL = new ShelfFilter(null, null, null, null);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookService bookService;

	@MockitoBean
	private SeriesService seriesService;

	@MockitoBean
	private BookSearchService bookSearchService;

	@MockitoBean
	private QueueService queueService;

	@MockitoBean
	private ShelfService shelfService;

	@Test
	void listShowsBooksWithAmazonLinkAndCover() throws Exception {
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(ShelfEntry.ofBook(card("https://capas.example/1.jpg"))));

		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("Dom Casmurro"), containsString("1 livro<"),
						containsString("href=\"https://www.amazon.com.br/s?k=Dom+Casmurro\""),
						containsString("src=\"https://capas.example/1.jpg\""),
						containsString("hx-post=\"/books/7/delete\""))));
	}

	@Test
	void listShowsSeriesAsOneExpandableItem() throws Exception {
		ShelfEntry series = new ShelfEntry(3L, "Trilogia do Realismo", null, null, List.of(card(null), card(null)));
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(series));

		mockMvc.perform(get("/"))
				.andExpect(content().string(allOf(containsString("<details"), containsString("Trilogia do Realismo"),
						containsString("2 volumes"), containsString("--count: 2"),
						containsString("--index: 1"), containsString("Quero ler (2)"),
						containsString("href=\"/series/3/volumes/new?language=PT\""),
						containsString("href=\"/series/3/edit\""), containsString("cover-stack\""),
						not(containsString("Próximo")))));
	}

	@Test
	void listShowsAndHighlightsTheNextVolume() throws Exception {
		BookCard next = new BookCard(8L, "Esaú e Jacó", null, null, Language.PT, ReadingStatus.QUERO_LER, null, null, null, false,
				"maio de 2027", true, "https://www.amazon.com.br/s?k=Esau");
		ShelfEntry series = new ShelfEntry(3L, "Trilogia do Realismo", null, next, List.of(card(null), next));
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(series));

		String html = mockMvc.perform(get("/")).andReturn().getResponse().getContentAsString();

		assertThat(html).containsOnlyOnce("Próximo:").containsOnlyOnce("Próximo a ler").containsOnlyOnce("ring-accent\">")
				.contains("Previsão: maio de 2027");
	}

	@Test
	void drawShowsABookFromTheFiltersOnTheScreen() throws Exception {
		ShelfFilter filter = new ShelfFilter(ReadingStatus.QUERO_LER, null, Language.PT, null);
		when(shelfService.draw(filter, 5L)).thenReturn(Optional.of(new DrawnBook(card(null), "Trilogia do Realismo", true)));

		mockMvc.perform(get("/books/draw").param("status", "QUERO_LER").param("language", "PT").param("except", "5"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("id=\"draw-dialog\""), containsString("Dom Casmurro"),
						containsString("Trilogia do Realismo"), containsString("hx-get=\"/books/draw?except=7\""),
						containsString("hx-post=\"/books/7/queue?queued=true\""), not(containsString("<html")))));
	}

	@Test
	void drawExplainsWhenThereIsNothingToChoose() throws Exception {
		when(shelfService.draw(any(), any())).thenReturn(Optional.empty());

		mockMvc.perform(get("/books/draw"))
				.andExpect(content().string(allOf(containsString("Nenhum livro para sortear"), not(containsString("Sortear outro")))));
	}

	@Test
	void drawIsOnlyOfferedOnTheWishlist() throws Exception {
		mockMvc.perform(get("/")).andExpect(content().string(containsString("Sortear leitura")));
		mockMvc.perform(get("/").param("status", "LIDO")).andExpect(content().string(not(containsString("Sortear leitura"))));
		mockMvc.perform(get("/books")).andExpect(content().string(not(containsString("Sortear leitura"))));
	}

	@Test
	void queueActionsKeepTheFiltersAndTheOpenSeries() throws Exception {
		ShelfEntry series = new ShelfEntry(3L, "Trilogia do Realismo", null, null, List.of(card(null)));
		when(shelfService.findSections(new ShelfFilter(ReadingStatus.QUERO_LER, null, Language.EN, null))).thenReturn(shelf(series));

		mockMvc.perform(post("/books/7/queue?queued=true").with(csrf()).param("status", "QUERO_LER").param("language", "EN")
				.param("openSeries", "3-PT"))
				.andExpect(content().string(allOf(containsString("id=\"shelf\""), containsString("open=\"open\""),
						containsString("hx-post=\"/books/7/queue?queued=true\""),
						containsString("hx-post=\"/series/3/queue?volumeLanguage=PT\""), not(containsString("<html")))));
		mockMvc.perform(post("/books/7/queue?queued=false").with(csrf())).andExpect(status().isOk());
		mockMvc.perform(post("/series/3/queue?volumeLanguage=PT").with(csrf()).param("language", "EN")).andExpect(status().isOk());

		verify(queueService).add(7L);
		verify(queueService).remove(7L);
		verify(queueService).addSeries(3L, Language.PT);
	}

	@ParameterizedTest
	@CsvSource({ "PT, false, true", "PT, true, false", "EN, false, false" })
	void releaseBadgeIsOnlyForPortugueseBooksNotReleased(Language language, boolean released, boolean visible) throws Exception {
		BookCard book = new BookCard(8L, "Duna", null, null, language, ReadingStatus.QUERO_LER, null, null, null, released, null, false,
				"https://www.amazon.com.br/s?k=Duna");
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(ShelfEntry.ofBook(book)));

		String html = mockMvc.perform(get("/")).andReturn().getResponse().getContentAsString();

		assertThat(html.contains("Não lançado")).isEqualTo(visible);
	}

	@Test
	void listShowsTheSeriesOwnCoverInsteadOfTheStack() throws Exception {
		ShelfEntry series = new ShelfEntry(3L, "Trilogia do Realismo", "https://capas.example/serie.jpg", null,
				List.of(card(null), card(null)));
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(series));

		mockMvc.perform(get("/"))
				.andExpect(content().string(allOf(containsString("src=\"https://capas.example/serie.jpg\""),
						not(containsString("cover-stack\"")))));
	}

	@Test
	void listOmitsImageWhenBookHasNoCover() throws Exception {
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(ShelfEntry.ofBook(card(null))));

		mockMvc.perform(get("/")).andExpect(content().string(not(containsString("<img"))));
	}

	@Test
	void listFiltersByStatus() throws Exception {
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.LENDO))).thenReturn(List.of());

		mockMvc.perform(get("/").param("status", "LENDO"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Nenhum livro em “Lendo”")));
	}

	@Test
	void listRejectsUnknownStatus() throws Exception {
		mockMvc.perform(get("/").param("status", "INVALIDO")).andExpect(status().isBadRequest());
	}

	@Test
	void homeOpensOnTheWishlistAndAllBooksIsTheLastTab() throws Exception {
		String html = mockMvc.perform(get("/")).andReturn().getResponse().getContentAsString();

		assertThat(html).contains("Nenhum livro em “Quero ler”").containsOnlyOnce("aria-current=\"page\"")
				.containsSubsequence("aria-current=\"page\">Quero ler<", ">Lendo<", ">Lido<", ">Abandonado<", ">Todos<");
	}

	@Test
	void listAllShowsBooksOfEveryStatus() throws Exception {
		when(shelfService.findSections(ALL)).thenReturn(shelf(ShelfEntry.ofBook(card(null))));

		mockMvc.perform(get("/books"))
				.andExpect(content().string(allOf(containsString("Dom Casmurro"),
						containsString("aria-current=\"page\">Todos<"))));
	}

	@Test
	void listAllShowsEmptyState() throws Exception {
		mockMvc.perform(get("/books")).andExpect(content().string(containsString("Sua estante está vazia")));
	}

	@Test
	void deleteReturnsOnlyTheShelfWithTheSameFilters() throws Exception {
		mockMvc.perform(post("/books/7/delete").with(csrf()).param("status", "LIDO").param("q", "duna"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("id=\"shelf\""), not(containsString("<html")))));

		verify(bookService).delete(7L);
		verify(shelfService).findSections(new ShelfFilter(ReadingStatus.LIDO, "duna", null, null));
	}

	@Test
	void filtersAreCombinedAndKeptInTheTabsAndFields() throws Exception {
		ShelfFilter filter = new ShelfFilter(ReadingStatus.LIDO, "duna", Language.EN, "Fantasia");
		when(shelfService.findSections(filter)).thenReturn(shelf(ShelfEntry.ofBook(card(null))));
		when(shelfService.findGenres()).thenReturn(List.of("Biografia", "Fantasia"));

		mockMvc.perform(get("/").param("status", "LIDO").param("q", " duna ").param("language", "EN").param("genre", "Fantasia"))
				.andExpect(content().string(allOf(containsString("1 livro encontrado"), containsString("value=\"duna\""),
						containsString("value=\"EN\" selected"), containsString("value=\"Fantasia\" selected"),
						containsString("href=\"/books?q=duna&amp;language=EN&amp;genre=Fantasia\""),
						containsString("href=\"/?status=LIDO\">Limpar filtros"))));
	}

	@Test
	void blankFiltersAreIgnored() throws Exception {
		mockMvc.perform(get("/books").param("q", "").param("language", "").param("genre", "")).andExpect(status().isOk());

		verify(shelfService).findSections(ALL);
	}

	@Test
	void emptySearchOffersToLookInEveryTab() throws Exception {
		mockMvc.perform(get("/").param("q", "duna"))
				.andExpect(content().string(allOf(containsString("Nenhum livro encontrado em “Quero ler”"),
						containsString(">Procurar em todos<"), containsString("href=\"/?status=QUERO_LER\">Limpar filtros"))));
	}

	@Test
	void createSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/books").with(csrf()).param("title", "Dom Casmurro").param("language", "PT").param("status", "LIDO"))
				.andExpect(redirectedUrl("/?status=LIDO"));

		InOrder order = inOrder(bookSearchService, bookService);
		order.verify(bookSearchService).fillMissingCovers(any());
		order.verify(bookService).create(any());
	}

	@Test
	void createReturnsFormWithErrorsWhenInvalid() throws Exception {
		mockMvc.perform(post("/books").with(csrf()).param("title", "  ").param("isbn", "123").param("pageCount", "abc")
				.param("coverUrl", "javascript:alert(1)").param("rating", "6"))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("bookForm", "title", "isbn", "pageCount", "coverUrl", "rating"))
				.andExpect(content().string(containsString("Informe o título")))
				.andExpect(content().string(containsString("Informe um número inteiro")));

		verify(bookService, never()).create(any());
	}

	@Test
	void createShowsDuplicateIsbnOnField() throws Exception {
		when(bookService.create(any())).thenThrow(new FieldConflictException("isbn", "Já existe um livro com este ISBN"));

		mockMvc.perform(post("/books").with(csrf()).param("title", "1984").param("isbn", "978-85-359-1484-9"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já existe um livro com este ISBN")));
	}

	@Test
	void editFillsForm() throws Exception {
		BookForm form = new BookForm();
		form.setTitle("Dom Casmurro");
		when(bookService.findForm(1L)).thenReturn(form);

		mockMvc.perform(get("/books/1/edit"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("action=\"/books/1\"")))
				.andExpect(content().string(containsString("value=\"Dom Casmurro\"")));
	}

	@Test
	void formHasEachFieldOnlyOnce() throws Exception {
		String html = mockMvc.perform(get("/books/new")).andReturn().getResponse().getContentAsString();

		assertThat(List.of("title", "author", "language", "status", "seriesName", "volumeNumber", "isbn", "pageCount",
				"genre", "coverUrl", "finishedYear", "finishedOn", "rating", "releasedInBrazil", "releaseForecast"))
				.allSatisfy(field -> assertThat(html).containsOnlyOnce(" name=\"" + field + "\""));
	}

	@Test
	void updateSavesAndRedirects() throws Exception {
		mockMvc.perform(post("/books/1").with(csrf()).param("title", "Dom Casmurro"))
				.andExpect(redirectedUrl("/?status=QUERO_LER"));

		verify(bookService).update(eq(1L), any());
	}

	/** O navegador não envia caixa desmarcada; o campo "_" avisa que ela estava na tela. */
	@ParameterizedTest
	@CsvSource({ "_releasedInBrazil, false", "other, true" })
	void uncheckedReleaseIsOnlyReadWhenTheFieldWasOnTheScreen(String field, boolean released) throws Exception {
		mockMvc.perform(post("/books/1").with(csrf()).param("title", "Dom Casmurro").param(field, "on"));

		verify(bookService).update(eq(1L), assertArg(form -> assertThat(form.isReleasedInBrazil()).isEqualTo(released)));
	}

	@Test
	void missingBookReturnsNotFoundPage() throws Exception {
		when(bookService.findForm(99L)).thenThrow(new BookNotFoundException(99L));

		mockMvc.perform(get("/books/99/edit"))
				.andExpect(status().isNotFound())
				.andExpect(content().string(containsString("Não encontrado")));
	}

	@Test
	void updateStatusReturnsOnlyTheShelfWithTheSameFilterAndOpenSeries() throws Exception {
		ShelfEntry series = new ShelfEntry(3L, "Trilogia do Realismo", null, null, List.of(card(null)));
		when(shelfService.findSections(ALL.withStatus(ReadingStatus.QUERO_LER))).thenReturn(shelf(series));

		mockMvc.perform(post("/books/7/status").with(csrf()).param("newStatus", "LENDO").param("status", "QUERO_LER")
				.param("openSeries", "3-PT"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("id=\"shelf\""), containsString("open=\"open\""),
						not(containsString("<html")), not(containsString("showModal")))));

		verify(bookService).updateStatus(7L, ReadingStatus.LENDO);
	}

	@Test
	void markingAsFinishedOffersDateAndRatingAlreadyFilled() throws Exception {
		BookForm book = new BookForm();
		book.setTitle("Dom Casmurro");
		book.setFinishedOn(LocalDate.of(2024, 5, 10));
		book.setRating(4);
		when(bookService.findForm(7L)).thenReturn(book);

		mockMvc.perform(post("/books/7/status").with(csrf()).param("newStatus", "LIDO"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("showModal"), containsString("Dom Casmurro"),
						containsString("hx-post=\"/books/7/finish\""), containsString("value=\"2024-05-10\""),
						containsString("<option value=\"4\" selected"))));

		verify(bookService).updateStatus(7L, ReadingStatus.LIDO);
	}

	@Test
	void markingAsFinishedSuggestsTheCurrentYear() throws Exception {
		BookForm book = new BookForm();
		book.setTitle("Dom Casmurro");
		when(bookService.findForm(7L)).thenReturn(book);

		mockMvc.perform(post("/books/7/status").with(csrf()).param("newStatus", "LIDO"))
				.andExpect(content().string(containsString("name=\"finishedYear\" value=\"" + Year.now() + "\"")));
	}

	@ParameterizedTest
	@CsvSource({ "2999, Informe um ano entre 1900 e o atual", "26, Informe um ano entre 1900 e o atual", "abc, Informe um ano válido" })
	void finishExplainsAnInvalidYear(String year, String message) throws Exception {
		BookForm book = new BookForm();
		book.setTitle("Dom Casmurro");
		when(bookService.findForm(7L)).thenReturn(book);

		mockMvc.perform(post("/books/7/finish").with(csrf()).param("finishedYear", year))
				.andExpect(content().string(allOf(containsString("showModal"), containsString(message))));

		verify(bookService, never()).finish(any(), any());
	}

	@Test
	void finishAcceptsBlankDateAndRating() throws Exception {
		mockMvc.perform(post("/books/7/finish").with(csrf()).param("finishedYear", "").param("finishedOn", "").param("rating", ""))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("showModal"))));

		verify(bookService).finish(eq(7L), assertArg(form -> {
			assertThat(form.getFinishedYear()).isNull();
			assertThat(form.getFinishedOn()).isNull();
			assertThat(form.getRating()).isNull();
		}));
	}

	@Test
	void finishKeepsDialogOpenWhenDateIsInTheFuture() throws Exception {
		BookForm book = new BookForm();
		book.setTitle("Dom Casmurro");
		when(bookService.findForm(7L)).thenReturn(book);

		mockMvc.perform(post("/books/7/finish").with(csrf()).param("finishedOn", "2999-01-01"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("showModal"),
						containsString("A data não pode estar no futuro"))));

		verify(bookService, never()).finish(any(), any(FinishReadingForm.class));
	}

	private BookCard card(String coverUrl) {
		return new BookCard(7L, "Dom Casmurro", "Machado de Assis", coverUrl, Language.PT, ReadingStatus.QUERO_LER, null, null, null,
				true, null, false, "https://www.amazon.com.br/s?k=Dom+Casmurro");
	}

	private List<ShelfSection> shelf(ShelfEntry entry) {
		return List.of(new ShelfSection(Language.PT, entry.books().size(), List.of(entry)));
	}

}
