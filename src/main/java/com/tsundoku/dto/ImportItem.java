package com.tsundoku.dto;

/** Uma linha da prévia da importação: o livro que será salvo e se ele está marcado. */
public class ImportItem {

	private boolean selected = true;

	/** Linha original da lista, para conferência. */
	private String line;

	private BookForm book = new BookForm();

	/** Aviso exibido junto do livro, como o de que ele já está na estante. */
	private String notice;

	/** Indica se o livro tem dados que vieram da busca, e não da lista. */
	public boolean hasSuggestion() {
		return book.getIsbn() != null || book.getCoverUrl() != null || book.getPageCount() != null;
	}

	public void clearSuggestion() {
		book.setIsbn(null);
		book.setCoverUrl(null);
		book.setPageCount(null);
	}

	public boolean isSelected() {
		return selected;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public String getLine() {
		return line;
	}

	public void setLine(String line) {
		this.line = line;
	}

	public BookForm getBook() {
		return book;
	}

	public void setBook(BookForm book) {
		this.book = book;
	}

	public String getNotice() {
		return notice;
	}

	public void setNotice(String notice) {
		this.notice = notice;
	}

}
