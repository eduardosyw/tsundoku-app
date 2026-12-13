package com.tsundoku.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

	/** A chave vai em um cabeçalho, e não na URL, para não aparecer em logs e mensagens de erro. */
	@Bean
	RestClient googleBooksRestClient(RestClient.Builder builder,
			@Value("${tsundoku.google-books.api-key:}") String apiKey) {
		builder.baseUrl("https://www.googleapis.com/books/v1");
		if (!apiKey.isBlank()) {
			builder.defaultHeader("X-goog-api-key", apiKey.strip());
		}
		return builder.build();
	}

	@Bean
	RestClient openLibraryRestClient(RestClient.Builder builder) {
		return builder.baseUrl("https://openlibrary.org").build();
	}

}
