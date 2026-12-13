package com.tsundoku.client.google;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
	@NullSource
	@ValueSource(strings = { "", " " })
	void returnsNullWhenThereIsNoCover(String url) {
		assertThat(CoverUrlSanitizer.sanitize(url)).isNull();
	}

}
