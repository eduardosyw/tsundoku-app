package com.tsundoku.controller;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

/** O que os formulários de livro e de série têm em comum. */
@ControllerAdvice(assignableTypes = { BookController.class, SeriesController.class })
public class FormControllerAdvice {

	/** Remove espaços nas pontas e trata campo vazio como null. */
	@InitBinder
	void trimStrings(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@ModelAttribute("languages")
	Language[] languages() {
		return Language.values();
	}

	@ModelAttribute("statuses")
	ReadingStatus[] statuses() {
		return ReadingStatus.values();
	}

}
