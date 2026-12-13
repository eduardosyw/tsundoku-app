package com.tsundoku.service;

public class BookNotFoundException extends RuntimeException {

	public BookNotFoundException(Long id) {
		super("Livro não encontrado: " + id);
	}

}
