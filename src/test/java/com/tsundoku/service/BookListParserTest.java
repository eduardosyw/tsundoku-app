package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.tsundoku.model.Language;
import com.tsundoku.service.BookListParser.Entry;

class BookListParserTest {

	@Test
	void readsTheWhatsappListWithHeadersDashesAndSeries() {
		List<Entry> entries = BookListParser.parse("""
				PORTUGUÊS:
				mistborn segunda era (série de 4 livros)
				os demônios - joe abercrombie
				o andar do bêbado

				INGLÊS:
				Educated – Tara Westover
				""", Language.PT);

		assertThat(entries).extracting(Entry::title, Entry::author, Entry::language, Entry::volumeCount)
				.containsExactly(tuple("mistborn segunda era", null, Language.PT, 4),
						tuple("os demônios", "joe abercrombie", Language.PT, null),
						tuple("o andar do bêbado", null, Language.PT, null),
						tuple("Educated", "Tara Westover", Language.EN, null));
	}

	@ParameterizedTest
	@ValueSource(strings = { "EN:", "inglês", "*INGLÊS:*", "Ingles :", "[10:05, 12/12/2026] Fulano: INGLÊS:" })
	void recognizesLanguageHeaders(String header) {
		assertThat(BookListParser.parse(header + "\nDune", Language.PT)).extracting(Entry::language)
				.containsExactly(Language.EN);
	}

	@Test
	void usesTheChosenLanguageBeforeTheFirstHeader() {
		assertThat(BookListParser.parse("Dune\nPT:\nDuna", Language.EN)).extracting(Entry::language)
				.containsExactly(Language.EN, Language.PT);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			- Duna                                 | Duna                  |
			1. Duna - Frank Herbert                | Duna                  | Frank Herbert
			✅ *Duna* – Frank Herbert              | Duna*                 | Frank Herbert
			[10:05, 12/12/2026] Fulano: Duna       | Duna                  |
			1984                                   | 1984                  |
			Homem-Aranha                           | Homem-Aranha          |
			Ikigai - Nova edição - Héctor García   | Ikigai - Nova edição  | Héctor García
			""")
	void cleansTheLineAndSeparatesTheAuthor(String line, String title, String author) {
		assertThat(BookListParser.parse(line, Language.PT)).extracting(Entry::title, Entry::author)
				.containsExactly(tuple(title, author));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Duna (série)                        | Duna | 2
			Duna (trilogia) - Frank Herbert     | Duna | 3
			Duna - Frank Herbert (6 volumes)    | Duna | 6
			""")
	void recognizesSeries(String line, String title, int volumeCount) {
		assertThat(BookListParser.parse(line, Language.PT)).extracting(Entry::title, Entry::volumeCount)
				.containsExactly(tuple(title, volumeCount));
	}

	@Test
	void keepsOtherParenthesesInTheTitle() {
		assertThat(BookListParser.parse("Fundação (edição de luxo)", Language.PT).getFirst().isSeries()).isFalse();
	}

	@Test
	void ignoresLinesWithoutText() {
		assertThat(BookListParser.parse("\n  \n---\n🎉\n", Language.PT)).isEmpty();
	}

}
