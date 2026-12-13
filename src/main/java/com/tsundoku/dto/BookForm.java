package com.tsundoku.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;

import org.springframework.format.annotation.DateTimeFormat;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class BookForm {

	@NotBlank(message = "Informe o título")
	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String title;

	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String author;

	@Pattern(regexp = "(\\d[\\s-]*){9}[\\dXx]|(\\d[\\s-]*){12}\\d", message = "Informe um ISBN de 10 ou 13 dígitos")
	private String isbn;

	@Size(max = 1000, message = "Use no máximo {max} caracteres")
	@Pattern(regexp = "https?://\\S+", message = "Informe um endereço que comece com http:// ou https://")
	private String coverUrl;

	@Positive(message = "Informe um número maior que zero")
	private Integer pageCount;

	@NotNull(message = "Escolha o idioma")
	private Language language = Language.PT;

	@Size(max = 100, message = "Use no máximo {max} caracteres")
	private String genre;

	@NotNull(message = "Escolha o status")
	private ReadingStatus status = ReadingStatus.QUERO_LER;

	@Min(value = 1, message = "A nota vai de 1 a 5")
	@Max(value = 5, message = "A nota vai de 1 a 5")
	private Integer rating;

	@ReadingYear
	private Year finishedYear;

	@PastOrPresent(message = "A data não pode estar no futuro")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate finishedOn;

	private boolean releasedInBrazil = true;

	@Size(max = 100, message = "Use no máximo {max} caracteres")
	private String releaseForecast;

	@Size(max = 300, message = "Use no máximo {max} caracteres")
	private String seriesName;

	@DecimalMin(value = "0", message = "O volume não pode ser negativo")
	@Digits(integer = 4, fraction = 1, message = "Use um número como 1 ou 1.5")
	private BigDecimal volumeNumber;

	public static BookForm from(Book book) {
		BookForm form = new BookForm();
		form.title = book.getTitle();
		form.author = book.getAuthor();
		form.isbn = book.getIsbn();
		form.coverUrl = book.getCoverUrl();
		form.pageCount = book.getPageCount();
		form.language = book.getLanguage();
		form.genre = book.getGenre();
		form.status = book.getStatus();
		form.rating = book.getRating();
		form.finishedYear = book.getFinishedYear();
		form.finishedOn = book.getFinishedOn();
		form.releasedInBrazil = book.isReleasedInBrazil();
		form.releaseForecast = book.getReleaseForecast();
		form.seriesName = book.getSeries() == null ? null : book.getSeries().getName();
		form.volumeNumber = book.getVolumeNumber();
		return form;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getCoverUrl() {
		return coverUrl;
	}

	public void setCoverUrl(String coverUrl) {
		this.coverUrl = coverUrl;
	}

	public Integer getPageCount() {
		return pageCount;
	}

	public void setPageCount(Integer pageCount) {
		this.pageCount = pageCount;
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

	public ReadingStatus getStatus() {
		return status;
	}

	public void setStatus(ReadingStatus status) {
		this.status = status;
	}

	public Integer getRating() {
		return rating;
	}

	public void setRating(Integer rating) {
		this.rating = rating;
	}

	public Year getFinishedYear() {
		return finishedYear;
	}

	public void setFinishedYear(Year finishedYear) {
		this.finishedYear = finishedYear;
	}

	public LocalDate getFinishedOn() {
		return finishedOn;
	}

	public void setFinishedOn(LocalDate finishedOn) {
		this.finishedOn = finishedOn;
	}

	public boolean isReleasedInBrazil() {
		return releasedInBrazil;
	}

	public void setReleasedInBrazil(boolean releasedInBrazil) {
		this.releasedInBrazil = releasedInBrazil;
	}

	public String getReleaseForecast() {
		return releaseForecast;
	}

	public void setReleaseForecast(String releaseForecast) {
		this.releaseForecast = releaseForecast;
	}

	public String getSeriesName() {
		return seriesName;
	}

	public void setSeriesName(String seriesName) {
		this.seriesName = seriesName;
	}

	public BigDecimal getVolumeNumber() {
		return volumeNumber;
	}

	public void setVolumeNumber(BigDecimal volumeNumber) {
		this.volumeNumber = volumeNumber;
	}

	/** Indica se algum campo além de número, título e status foi preenchido. */
	public boolean hasDetails() {
		return isbn != null || coverUrl != null || pageCount != null || rating != null || finishedYear != null
				|| finishedOn != null;
	}

}
