package com.tsundoku.client.openlibrary;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Só os campos da resposta da Open Library que o sistema usa. */
record OpenLibraryBook(String title, List<Author> authors, @JsonProperty("number_of_pages") Integer pageCount,
		Cover cover) {

	record Author(String name) {
	}

	record Cover(String large) {
	}

}
