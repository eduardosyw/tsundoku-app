package com.tsundoku.dto;

import java.util.ArrayList;
import java.util.List;

/** Prévia da importação, editável antes de salvar. */
public class ImportForm {

	private List<ImportItem> items = new ArrayList<>();

	private List<ImportSeries> series = new ArrayList<>();

	public List<ImportItem> getItems() {
		return items;
	}

	public void setItems(List<ImportItem> items) {
		this.items = items;
	}

	public List<ImportSeries> getSeries() {
		return series;
	}

	public void setSeries(List<ImportSeries> series) {
		this.series = series;
	}

	public boolean isEmpty() {
		return items.isEmpty() && series.isEmpty();
	}

	public boolean hasSelectedItems() {
		return items.stream().anyMatch(ImportItem::isSelected);
	}

}
