package com.tsundoku.controller;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.tsundoku.service.BookNotFoundException;
import com.tsundoku.service.SeriesNotFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler({ BookNotFoundException.class, SeriesNotFoundException.class })
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String handleNotFound(Model model) {
		model.addAttribute("status", HttpStatus.NOT_FOUND.value());
		return "error";
	}

}
