package com.tsundoku.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CoverUrlSanitizerTest {

	@Test
	void forcesHttpsRemovesCurlAndAsksForALargerImage() {
		String url = "http://books.google.com/books/content?id=66qAEAAAQBAJ&printsec=frontcover&img=1&zoom=1&edge=curl&source=gbs_api";

		assertThat(CoverUrlSanitizer.sanitize(url)).isEqualTo(
				"https://books.google.com/books/content?id=66qAEAAAQBAJ&printsec=frontcover&img=1&zoom=1&source=gbs_api&fife=w600");
	}

	@Test
	void keepsUrlThatWasAlreadySanitized() {
		String url = "https://books.google.com/books/content?id=66qAEAAAQBAJ&img=1&fife=w600";

		assertThat(CoverUrlSanitizer.sanitize(url)).isEqualTo(url);
	}

	@ParameterizedTest
	@CsvSource({ "http://capas.example/duna.jpg?edge=curl, https://capas.example/duna.jpg?edge=curl",
			"https://capas.example/books.google.com/a[1].jpg, https://capas.example/books.google.com/a[1].jpg" })
	void onlyForcesHttpsOnOtherSites(String url, String expected) {
		assertThat(CoverUrlSanitizer.sanitize(url)).isEqualTo(expected);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	void returnsNullWhenThereIsNoCover(String url) {
		assertThat(CoverUrlSanitizer.sanitize(url)).isNull();
	}

}
