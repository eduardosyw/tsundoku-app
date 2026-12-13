package com.tsundoku.client.google;

import org.springframework.web.util.UriComponentsBuilder;

/** Ajusta a URL de capa do Google Books, que vem em HTTP, com 128 px de largura e com o efeito de página dobrada. */
final class CoverUrlSanitizer {

	private static final String COVER_WIDTH = "w600";

	private CoverUrlSanitizer() {
	}

	static String sanitize(String url) {
		if (url == null || url.isBlank()) {
			return null;
		}
		return UriComponentsBuilder.fromUriString(url)
				.scheme("https")
				.replaceQueryParam("edge")
				.replaceQueryParam("fife", COVER_WIDTH)
				.build()
				.toUriString();
	}

}
