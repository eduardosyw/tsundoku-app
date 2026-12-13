package com.tsundoku.service;

final class Isbn {

	private Isbn() {
	}

	/** Deixa só dígitos (e o X final do ISBN-10), para "978-85-..." e "97885..." serem o mesmo livro. */
	static String normalize(String isbn) {
		if (isbn == null || isbn.isBlank()) {
			return null;
		}
		return isbn.replaceAll("[\\s-]", "").toUpperCase();
	}

	static boolean isIsbn(String normalized) {
		return normalized != null && normalized.matches("\\d{9}[\\dX]|\\d{13}");
	}

}
