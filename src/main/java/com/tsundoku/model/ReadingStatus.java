package com.tsundoku.model;

public enum ReadingStatus {

	QUERO_LER("Quero ler"),
	LENDO("Lendo"),
	LIDO("Lido"),
	ABANDONADO("Abandonado");

	private final String label;

	ReadingStatus(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

}
