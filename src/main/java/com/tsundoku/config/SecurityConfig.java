package com.tsundoku.config;

import java.io.IOException;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Login com um único usuário, definido por spring.security.user.name e spring.security.user.password. A proteção CSRF
 * já vem ligada: os formulários levam o token por causa do th:action, e o HTMX, pelo hx-headers do layout.html.
 */
@Configuration
public class SecurityConfig {

	private static final int ONE_YEAR = (int) Duration.ofDays(365).toSeconds();

	/**
	 * O cookie que mantém o login é assinado com a senha e com a rememberMeKey, e só vale após reiniciar se as duas
	 * continuarem iguais. O provider é criado aqui porque o padrão do Spring recodifica a senha em memória no primeiro
	 * login, com um valor aleatório, e isso invalidaria o cookie a cada reinício.
	 */
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService users,
			@Value("${tsundoku.remember-me.key}") String rememberMeKey) {
		return http
				.authenticationProvider(new DaoAuthenticationProvider(users))
				.authorizeHttpRequests(requests -> requests
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers("/login", "/css/**", "/js/**").permitAll()
						.anyRequest().authenticated())
				.formLogin(login -> login.loginPage("/login"))
				.rememberMe(remember -> remember.alwaysRemember(true).tokenValiditySeconds(ONE_YEAR).key(rememberMeKey))
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint((request, response, ex) -> askForLogin(request, response))
						.accessDeniedHandler((request, response, ex) -> askForLogin(request, response)))
				.build();
	}

	/**
	 * Chamado quando não há login ou quando a sessão expirou com a página aberta. Se o pedido veio do HTMX, um
	 * redirecionamento colocaria a tela de login dentro da estante, então a resposta manda recarregar a página inteira.
	 */
	private void askForLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (request.getHeader("HX-Request") != null) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setHeader("HX-Refresh", "true");
			return;
		}
		response.sendRedirect(request.getContextPath() + "/login");
	}

}
