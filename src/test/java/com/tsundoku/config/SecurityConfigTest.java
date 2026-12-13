package com.tsundoku.config;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tsundoku.controller.BookController;
import com.tsundoku.controller.LoginController;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.BookService;
import com.tsundoku.service.SeriesService;
import com.tsundoku.service.ShelfService;

@WebMvcTest(controllers = { LoginController.class, BookController.class },
		properties = { "spring.security.user.name=leitor", "spring.security.user.password=senha-de-teste" })
@Import(SecurityConfig.class)
class SecurityConfigTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookService bookService;

	@MockitoBean
	private SeriesService seriesService;

	@MockitoBean
	private ShelfService shelfService;

	@MockitoBean
	private BookSearchService bookSearchService;

	@Test
	void asksForLoginBeforeShowingAnyPage() throws Exception {
		mockMvc.perform(get("/")).andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/books/1/edit")).andExpect(redirectedUrl("/login"));
		mockMvc.perform(post("/books/1/delete").with(csrf())).andExpect(redirectedUrl("/login"));

		verifyNoInteractions(bookService, shelfService);
	}

	@Test
	void loginPageAndStylesAreOpenAndHideTheMenu() throws Exception {
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("name=\"_csrf\""), not(containsString("Sair")))));
		mockMvc.perform(get("/css/theme.css")).andExpect(status().isOk());
	}

	@Test
	void acceptsOnlyTheConfiguredUser() throws Exception {
		mockMvc.perform(formLogin().user("leitor").password("senha-de-teste"))
				.andExpect(authenticated().withUsername("leitor"))
				.andExpect(redirectedUrl("/"));
		mockMvc.perform(formLogin().user("leitor").password("errada"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void logoutGoesBackToTheLoginPage() throws Exception {
		mockMvc.perform(logout()).andExpect(unauthenticated()).andExpect(redirectedUrl("/login?logout"));
		mockMvc.perform(get("/login").param("logout", "")).andExpect(content().string(containsString("Você saiu")));
	}

	@Test
	@WithMockUser
	void pagesCarryTheCsrfTokenForHtmxAndTheLogoutButton() throws Exception {
		mockMvc.perform(get("/")).andExpect(content()
				.string(allOf(containsString("hx-headers=\"{&quot;X-CSRF-TOKEN&quot;"), containsString("Sair"))));
	}

	@Test
	@WithMockUser
	void refusesActionsWithoutTheCsrfToken() throws Exception {
		mockMvc.perform(post("/books/1/delete")).andExpect(redirectedUrl("/login"));

		verifyNoInteractions(bookService);
	}

	@Test
	void expiredSessionMakesHtmxReloadThePageInsteadOfShowingTheLoginInsideIt() throws Exception {
		mockMvc.perform(post("/books/1/status").header("HX-Request", "true").param("status", "LIDO"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("HX-Refresh", "true"));
		mockMvc.perform(get("/books/search").header("HX-Request", "true").param("q", "duna"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("HX-Refresh", "true"));
	}

	@Test
	@WithMockUser
	void loggedUserSkipsTheLoginPage() throws Exception {
		mockMvc.perform(get("/login")).andExpect(redirectedUrl("/"));
	}

}
