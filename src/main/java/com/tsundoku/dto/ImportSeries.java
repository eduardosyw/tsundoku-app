package com.tsundoku.dto;

import com.tsundoku.model.Language;

/** Série encontrada na lista. A lista não traz os títulos dos volumes, então ela é cadastrada no formulário de série. */
public class ImportSeries {

	private String name;

	private String author;

	private Language language;

	private int volumeCount;

	private boolean onShelf;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public Language getLanguage() {
		return language;
	}

	public void setLanguage(Language language) {
		this.language = language;
	}

	public int getVolumeCount() {
		return volumeCount;
	}

	public void setVolumeCount(int volumeCount) {
		this.volumeCount = volumeCount;
	}

	public boolean isOnShelf() {
		return onShelf;
	}

	public void setOnShelf(boolean onShelf) {
		this.onShelf = onShelf;
	}

}
