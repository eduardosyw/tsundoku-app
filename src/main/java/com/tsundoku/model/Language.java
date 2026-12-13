package com.tsundoku.model;

public enum Language {

	PT("Português"),
	EN("Inglês");

	private final String label;

	Language(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

}
