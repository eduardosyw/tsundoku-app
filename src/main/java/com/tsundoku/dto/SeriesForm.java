package com.tsundoku.dto;

import java.util.ArrayList;
import java.util.List;

import com.tsundoku.model.Language;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro de uma série: os dados em comum são informados uma vez e valem para todos os volumes. */
public class SeriesForm {

	@NotBlank(message = "Informe o nome da série")
	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String name;

	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String author;

	@NotNull(message = "Escolha o idioma")
	private Language language = Language.PT;

	@Size(max = 100, message = "Use no máximo {max} caracteres")
	private String genre;

	@Valid
	@NotEmpty(message = "Adicione pelo menos um volume")
	private List<BookForm> volumes = new ArrayList<>();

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

	public String getGenre() {
		return genre;
	}

	public void setGenre(String genre) {
		this.genre = genre;
	}

	public List<BookForm> getVolumes() {
		return volumes;
	}

	public void setVolumes(List<BookForm> volumes) {
		this.volumes = volumes;
	}

}
