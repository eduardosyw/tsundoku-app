package com.tsundoku.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tsundoku.dto.SeriesForm;
import com.tsundoku.model.Language;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.SeriesService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/series")
public class SeriesController {

	private static final String FORM_VIEW = "series/form";

	/** Só o trecho dos volumes, que o HTMX troca na página sem recarregar o resto do formulário. */
	private static final String VOLUMES_FRAGMENT = FORM_VIEW + " :: volumes";

	private static final int INITIAL_VOLUMES = 2;

	private final SeriesService seriesService;

	private final BookSearchService bookSearchService;

	public SeriesController(SeriesService seriesService, BookSearchService bookSearchService) {
		this.seriesService = seriesService;
		this.bookSearchService = bookSearchService;
	}

	@GetMapping("/new")
	public String newSeries(Model model) {
		SeriesForm form = new SeriesForm();
		for (int i = 0; i < INITIAL_VOLUMES; i++) {
			seriesService.addVolume(form);
		}
		model.addAttribute("seriesForm", form);
		return FORM_VIEW;
	}

	@PostMapping
	public String create(@Valid @ModelAttribute("seriesForm") SeriesForm form, BindingResult result,
			RedirectAttributes redirect) {
		if (result.hasErrors()) {
			return FORM_VIEW;
		}
		bookSearchService.fillMissingCovers(form.getVolumes());
		try {
			seriesService.create(form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return FORM_VIEW;
		}
		redirect.addFlashAttribute("message", "Série adicionada.");
		return "redirect:/books";
	}

	/** Os dados já digitados voltam no próprio formulário; nada é salvo aqui. */
	@PostMapping("/new/volumes")
	public String addVolumeRow(@ModelAttribute("seriesForm") SeriesForm form, BindingResult result) {
		seriesService.addVolume(form);
		return VOLUMES_FRAGMENT;
	}

	@PostMapping("/new/volumes/{index}/remove")
	public String removeVolumeRow(@PathVariable("index") int index, @ModelAttribute("seriesForm") SeriesForm form,
			BindingResult result) {
		if (index < form.getVolumes().size()) {
			form.getVolumes().remove(index);
		}
		return VOLUMES_FRAGMENT;
	}

	/** Novo livro para uma série que já está na estante. */
	@GetMapping("/{id}/volumes/new")
	public String newVolume(@PathVariable("id") Long id, @RequestParam("language") Language language, Model model) {
		model.addAttribute("bookForm", seriesService.newVolume(id, language));
		model.addAttribute("seriesNames", seriesService.findNames());
		return "books/form";
	}

}
