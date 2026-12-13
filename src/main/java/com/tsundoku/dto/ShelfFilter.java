package com.tsundoku.dto;

import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

/**
 * Filtros da estante, que podem ser combinados. Um valor nulo não filtra nada.
 * @param status aba selecionada; nulo na aba "Todos"
 * @param q texto procurado no título, no autor e no nome da série
 * @param genre gênero exato, ou {@link #WITHOUT_GENRE}
 */
public record ShelfFilter(ReadingStatus status, String q, Language language, String genre) {

	/** Valor da opção "Sem gênero" em list.html. */
	public static final String WITHOUT_GENRE = "SEM_GENERO";

	public ShelfFilter withStatus(ReadingStatus newStatus) {
		return new ShelfFilter(newStatus, q, language, genre);
	}

	/** Indica se há algum filtro além da aba. */
	public boolean isRefined() {
		return q != null || language != null || genre != null;
	}

	public boolean isWithoutGenre() {
		return WITHOUT_GENRE.equals(genre);
	}

}
