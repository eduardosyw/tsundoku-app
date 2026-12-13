package com.tsundoku.client.google;

import java.util.List;

/** Só os campos da resposta do Google Books que o sistema usa. */
record GoogleBooksResponse(List<Volume> items) {

	record Volume(VolumeInfo volumeInfo) {
	}

	record VolumeInfo(String title, List<String> authors, List<Identifier> industryIdentifiers, Integer pageCount,
			String language, ImageLinks imageLinks) {
	}

	record Identifier(String type, String identifier) {
	}

	record ImageLinks(String thumbnail) {
	}

}
