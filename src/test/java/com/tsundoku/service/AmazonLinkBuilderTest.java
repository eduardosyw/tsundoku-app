package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.tsundoku.model.Book;

class AmazonLinkBuilderTest {

	@Test
	void searchesByIsbnWhenAvailable() {
		assertThat(AmazonLinkBuilder.build(book("1984", "George Orwell", "9788535914849")))
				.isEqualTo("https://www.amazon.com.br/s?k=9788535914849");
	}

	@Test
	void searchesByTitleAndAuthorWithoutIsbn() {
		assertThat(AmazonLinkBuilder.build(book("1984", "George Orwell", null)))
				.isEqualTo("https://www.amazon.com.br/s?k=1984+George+Orwell");
	}

	@Test
	void searchesByTitleAloneWithoutIsbnAndAuthor() {
		assertThat(AmazonLinkBuilder.build(book("1984", null, null)))
				.isEqualTo("https://www.amazon.com.br/s?k=1984");
	}

	@Test
	void encodesAccentsAndReservedCharacters() {
		assertThat(AmazonLinkBuilder.build(book("Orgulho & Preconceito: edição 100%", null, null)))
				.isEqualTo("https://www.amazon.com.br/s?k=Orgulho+%26+Preconceito%3A+edi%C3%A7%C3%A3o+100%25");
	}

	private Book book(String title, String author, String isbn) {
		Book book = new Book();
		book.setTitle(title);
		book.setAuthor(author);
		book.setIsbn(isbn);
		return book;
	}

}
