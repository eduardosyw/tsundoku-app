package com.tsundoku.controller;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

/** O que os formulários de livro, de série e de importação têm em comum. */
@ControllerAdvice(assignableTypes = { BookController.class, SeriesController.class, ImportController.class })
public class FormControllerAdvice {

	/** Remove espaços nas pontas, trata campo vazio como null e aceita listas do tamanho da importação (o padrão é 256). */
	@InitBinder
	void configure(WebDataBinder binder) {
		binder.setAutoGrowCollectionLimit(ImportController.MAX_LINES);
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
