package com.tsundoku.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "books")
public class Book {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 300)
	private String title;

	@Column(length = 300)
	private String author;

	@Column(length = 13, unique = true)
	private String isbn;

	@Column(length = 1000)
	private String coverUrl;

	private Integer pageCount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 2)
	private Language language;

	@Column(length = 100)
	private String genre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReadingStatus status;

	private Integer rating;

	private Year finishedYear;

	private LocalDate finishedOn;

	@Column(nullable = false)
	private boolean releasedInBrazil = true;

	@Column(length = 100)
	private String releaseForecast;

	private Integer queuePosition;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "series_id")
	private Series series;

	@Column(precision = 5, scale = 1)
	private BigDecimal volumeNumber;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	public Long getId() {
		return id;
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

	/** A fila é só para livros que ainda não foram começados. */
	public void setStatus(ReadingStatus status) {
		this.status = status;
		if (status != ReadingStatus.QUERO_LER) {
			queuePosition = null;
		}
	}

	public Integer getRating() {
		return rating;
	}

	public void setRating(Integer rating) {
		this.rating = rating;
	}

	public LocalDate getFinishedOn() {
		return finishedOn;
	}

	public Year getFinishedYear() {
		return finishedYear;
	}

	/** Ano e data mudam juntos: quando há data, o ano vem dela. Os dois podem ser nulos. */
	public void setFinished(Year year, LocalDate date) {
		this.finishedOn = date;
		this.finishedYear = date == null ? year : Year.from(date);
	}

	public boolean isReleasedInBrazil() {
		return releasedInBrazil;
	}

	public String getReleaseForecast() {
		return releaseForecast;
	}

	/** A previsão só faz sentido enquanto o livro não sai. */
	public void setRelease(boolean releasedInBrazil, String releaseForecast) {
		this.releasedInBrazil = releasedInBrazil;
		this.releaseForecast = releasedInBrazil ? null : releaseForecast;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Integer getQueuePosition() {
		return queuePosition;
	}

	public void setQueuePosition(Integer queuePosition) {
		this.queuePosition = queuePosition;
	}

	public boolean isQueued() {
		return queuePosition != null;
	}

	public Series getSeries() {
		return series;
	}

	/** Sem casa decimal à toa: o banco devolve 1.0, a tela mostra 1. */
	public BigDecimal getVolumeNumber() {
		return volumeNumber == null ? null : new BigDecimal(volumeNumber.stripTrailingZeros().toPlainString());
	}

	/** Série e volume mudam juntos: um livro avulso não tem número de volume. */
	public void setSeries(Series series, BigDecimal volumeNumber) {
		this.series = series;
		this.volumeNumber = series == null ? null : volumeNumber;
	}

}
