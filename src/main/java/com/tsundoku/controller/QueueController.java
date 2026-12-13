package com.tsundoku.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.tsundoku.service.QueueMove;
import com.tsundoku.service.QueueService;

/** Página da fila. Pôr um livro nela é uma ação da estante, e por isso fica no BookController. */
@Controller
@RequestMapping("/queue")
public class QueueController {

	private static final String PAGE_VIEW = "queue";

	/** Só a lista, que o HTMX troca na página. */
	private static final String LIST_FRAGMENT = PAGE_VIEW + " :: list";

	private final QueueService queueService;

	public QueueController(QueueService queueService) {
		this.queueService = queueService;
	}

	@GetMapping
	public String queue(Model model) {
		return showQueue(model, PAGE_VIEW);
	}

	@PostMapping("/{id}/move")
	public String move(@PathVariable("id") Long id, @RequestParam("to") QueueMove move, Model model) {
		queueService.move(id, move);
		return showQueue(model, LIST_FRAGMENT);
	}

	@PostMapping("/{id}/remove")
	public String remove(@PathVariable("id") Long id, Model model) {
		queueService.remove(id);
		return showQueue(model, LIST_FRAGMENT);
	}

	private String showQueue(Model model, String view) {
		model.addAttribute("queue", queueService.findQueue());
		return view;
	}

}
