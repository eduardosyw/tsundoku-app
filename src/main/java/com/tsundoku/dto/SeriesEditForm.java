package com.tsundoku.dto;

import com.tsundoku.model.Series;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O que pertence à série em si. Autor, idioma e gênero são de cada volume. */
public class SeriesEditForm {

	@NotBlank(message = "Informe o nome da série")
	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String name;

	@Size(max = 1000, message = "Use no máximo {max} caracteres")
	@Pattern(regexp = "https?://\\S+", message = "Informe um endereço que comece com http:// ou https://")
	private String coverUrl;

	public static SeriesEditForm from(Series series) {
		SeriesEditForm form = new SeriesEditForm();
		form.name = series.getName();
		form.coverUrl = series.getCoverUrl();
		return form;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCoverUrl() {
		return coverUrl;
	}

	public void setCoverUrl(String coverUrl) {
		this.coverUrl = coverUrl;
	}

}
