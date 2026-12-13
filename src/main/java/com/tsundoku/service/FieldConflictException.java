package com.tsundoku.service;

/** Valor válido por si só, mas que conflita com outro já cadastrado. Aponta o campo do formulário com o problema. */
public class FieldConflictException extends RuntimeException {

	private final String field;

	public FieldConflictException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}

	/** Mesmo conflito, com o campo localizado dentro de um formulário maior (ex.: "volumes[1].isbn"). */
	FieldConflictException nestedIn(String path) {
		return new FieldConflictException(path + "." + field, getMessage());
	}

}
