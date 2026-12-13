package com.tsundoku.dto;

import java.time.Year;
import java.util.List;

/** Livros lidos, agrupados por ano, e os totais mostrados no topo da página. */
public record History(Year currentYear, List<HistoryYear> years) {

	public int currentYearCount() {
		return years.stream().filter(group -> currentYear.equals(group.year())).mapToInt(group -> group.books().size()).sum();
	}

	public int total() {
		return years.stream().mapToInt(group -> group.books().size()).sum();
	}

}
