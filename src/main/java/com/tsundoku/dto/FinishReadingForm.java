package com.tsundoku.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;

/** Detalhes oferecidos ao marcar um livro como lido. Os dois são opcionais. */
public class FinishReadingForm {

	@PastOrPresent(message = "A data não pode estar no futuro")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate finishedOn;

	@Min(value = 1, message = "A nota vai de 1 a 5")
	@Max(value = 5, message = "A nota vai de 1 a 5")
	private Integer rating;

	/** Aproveita data e nota que o livro já tenha, para não apagá-las sem querer. */
	public static FinishReadingForm from(BookForm book) {
		FinishReadingForm form = new FinishReadingForm();
		form.finishedOn = book.getFinishedOn();
		form.rating = book.getRating();
		return form;
	}

	public LocalDate getFinishedOn() {
		return finishedOn;
	}

	public void setFinishedOn(LocalDate finishedOn) {
		this.finishedOn = finishedOn;
	}

	public Integer getRating() {
		return rating;
	}

	public void setRating(Integer rating) {
		this.rating = rating;
	}

}
