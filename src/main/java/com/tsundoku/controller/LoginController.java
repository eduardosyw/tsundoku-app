package com.tsundoku.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

	/** Só mostra a tela: quem confere usuário e senha (POST /login) é o Spring Security. */
	@GetMapping("/login")
	public String login(Principal principal, Model model) {
		if (principal != null) {
			return "redirect:/";
		}
		model.addAttribute("hideMenu", true);
		return "login";
	}

}
