package com.tsundoku.client;

import java.util.regex.Pattern;

import org.springframework.web.util.UriComponentsBuilder;

/** Ajusta o endereço de uma capa antes de ele ser salvo. */
public final class CoverUrlSanitizer {

	private static final Pattern GOOGLE_BOOKS = Pattern.compile("https://books\\.google\\.[a-z.]+/.*",
			Pattern.CASE_INSENSITIVE);

	private static final String COVER_WIDTH = "w600";

	private CoverUrlSanitizer() {
	}

	/** Força HTTPS. As capas do Google Books vêm com 128 px e efeito de página dobrada, então também são corrigidas. */
	public static String sanitize(String url) {
		if (url == null || url.isBlank()) {
			return null;
		}
		String secureUrl = url.strip().replaceFirst("(?i)^http://", "https://");
		if (!GOOGLE_BOOKS.matcher(secureUrl).matches()) {
			return secureUrl;
		}
		return UriComponentsBuilder.fromUriString(secureUrl)
				.replaceQueryParam("edge")
				.replaceQueryParam("fife", COVER_WIDTH)
				.build()
				.toUriString();
	}

}
