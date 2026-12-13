package com.tsundoku.service;

public class DuplicateIsbnException extends RuntimeException {

	public DuplicateIsbnException(String isbn) {
		super("Já existe um livro com o ISBN " + isbn);
	}

}
