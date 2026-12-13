package com.tsundoku.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tsundoku.client.BookSearchException;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.ImportForm;
import com.tsundoku.dto.ImportItem;
import com.tsundoku.model.Language;
import com.tsundoku.service.BookSearchService;
import com.tsundoku.service.FieldConflictException;
import com.tsundoku.service.ImportService;

/** Importação em três passos: colar a lista, conferir a prévia e salvar. */
@Controller
@RequestMapping("/import")
public class ImportController {

	private static final String PASTE_VIEW = "import/paste";

	private static final String PREVIEW_VIEW = "import/preview";

	/** Só um livro da prévia, que o HTMX troca sem mexer nos outros. */
	private static final String ITEM_VIEW = "import/item-update";

	/** O server.tomcat.max-parameter-count precisa acompanhar este valor: cada livro da prévia tem cerca de 10 campos. */
	static final int MAX_LINES = 500;

	private final ImportService importService;

	private final BookSearchService bookSearchService;

	private final Validator validator;

	public ImportController(ImportService importService, BookSearchService bookSearchService, Validator mvcValidator) {
		this.importService = importService;
		this.bookSearchService = bookSearchService;
		this.validator = mvcValidator;
	}

	@GetMapping
	public String paste(Model model) {
		model.addAttribute("language", Language.PT);
		return PASTE_VIEW;
	}

	@PostMapping("/preview")
	public String preview(@RequestParam(name = "text", defaultValue = "") String text,
			@RequestParam("language") Language language, Model model) {
		model.addAttribute("text", text);
		model.addAttribute("language", language);
		if (text.lines().count() > MAX_LINES) {
			model.addAttribute("error", "Cole no máximo " + MAX_LINES + " linhas por vez.");
			return PASTE_VIEW;
		}
		ImportForm form = importService.preview(text, language);
		if (form.isEmpty()) {
			model.addAttribute("error", "Não encontrei nenhum livro. Cole a lista com um livro por linha.");
			return PASTE_VIEW;
		}
		model.addAttribute("importForm", form);
		model.addAttribute("autoSearch", true);
		return PREVIEW_VIEW;
	}

	/** A prévia chama este endereço para cada livro, um por vez, para uma lista longa não travar a tela. */
	@GetMapping("/items/{index}/suggestion")
	public String suggest(@PathVariable("index") int index, @ModelAttribute("importForm") ImportForm form,
			BindingResult result) {
		ImportItem item = form.getItems().get(index);
		BookForm book = item.getBook();
		if (book.getTitle() == null) {
			item.setNotice("Digite o título para buscar.");
			return ITEM_VIEW;
		}
		try {
			bookSearchService.suggest(book.getTitle(), book.getAuthor(), book.getLanguage()).ifPresentOrElse(
					suggestion -> importService.applySuggestion(item, suggestion),
					() -> {
						item.clearSuggestion();
						item.setNotice("Não encontrei este título. Corrija e busque de novo, ou importe sem capa.");
					});
		}
		catch (BookSearchException ex) {
			item.setNotice("A busca não respondeu. Tente de novo em instantes ou importe sem capa.");
		}
		return ITEM_VIEW;
	}

	@GetMapping("/items/{index}/original")
	public String restoreOriginal(@PathVariable("index") int index, @ModelAttribute("importForm") ImportForm form,
			BindingResult result) {
		importService.restoreOriginal(form.getItems().get(index));
		return ITEM_VIEW;
	}

	@PostMapping
	public String save(@ModelAttribute("importForm") ImportForm form, BindingResult result,
			RedirectAttributes redirect) {
		validateSelected(form, result);
		if (result.hasErrors()) {
			return PREVIEW_VIEW;
		}
		int saved;
		try {
			saved = importService.save(form);
		}
		catch (FieldConflictException ex) {
			result.rejectValue(ex.getField(), "conflict", ex.getMessage());
			return PREVIEW_VIEW;
		}
		redirect.addFlashAttribute("message", saved == 1 ? "1 livro importado." : saved + " livros importados.");
		return "redirect:/";
	}

	/** Só os livros marcados são validados: um erro em uma linha descartada não pode impedir a importação. */
	private void validateSelected(ImportForm form, BindingResult result) {
		if (!form.hasSelectedItems()) {
			result.reject("empty", "Marque pelo menos um livro para importar.");
		}
		List<ImportItem> items = form.getItems();
		for (int i = 0; i < items.size(); i++) {
			if (items.get(i).isSelected()) {
				result.pushNestedPath("items[" + i + "].book");
				validator.validate(items.get(i).getBook(), result);
				result.popNestedPath();
			}
		}
	}

}
