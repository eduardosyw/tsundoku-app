package com.tsundoku.service;

public class SeriesNotFoundException extends RuntimeException {

	public SeriesNotFoundException(Long id) {
		super("Série não encontrada: " + id);
	}

}
