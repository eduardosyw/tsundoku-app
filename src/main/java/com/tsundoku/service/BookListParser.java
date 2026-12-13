package com.tsundoku.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.tsundoku.model.Language;

/** Lê a lista colada do WhatsApp: um livro por linha, com cabeçalhos de idioma opcionais. */
final class BookListParser {

	private static final int DEFAULT_VOLUMES = 2;

	/** "[10:05, 12/12/2026] Fulano: ", que o WhatsApp Web acrescenta ao copiar várias mensagens. */
	private static final Pattern MESSAGE_PREFIX = Pattern.compile("^\\[[^\\]]*\\d{1,2}:\\d{2}[^\\]]*\\][^:]*:\\s*");

	/** Marcadores, emojis e a formatação de negrito e itálico do WhatsApp nas pontas da linha. */
	private static final String DECORATION = "[\\s*_~•·–—\\-\\p{So}\\x{FE0F}]+";

	private static final Pattern EDGES = Pattern.compile("^" + DECORATION + "|" + DECORATION + "$");

	private static final Pattern NUMBERING = Pattern.compile("^\\d+[.)]\\s+");

	/** Um traço só separa título e autor se tiver espaço: "Homem-Aranha" continua inteiro. */
	private static final Pattern SEPARATOR = Pattern.compile("\\s+[-–—]\\s*|\\s*[–—]\\s+");

	/** "(série de 4 livros)", "(trilogia)", "(3 volumes)". */
	private static final Pattern SERIES = Pattern.compile("\\(([^)]*(?:s[ée]rie|trilogia|\\d+\\s+(?:livros|volumes))[^)]*)\\)",
			Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

	private static final Pattern NUMBER = Pattern.compile("\\d{1,3}");

	private BookListParser() {
	}

	/**
	 * Linha reconhecida como livro ou como série.
	 * @param volumeCount quantidade de volumes; nulo quando é um livro avulso
	 */
	record Entry(String line, String title, String author, Language language, Integer volumeCount) {

		boolean isSeries() {
			return volumeCount != null;
		}

	}

	/** @param language idioma das linhas que vierem antes do primeiro cabeçalho */
	static List<Entry> parse(String text, Language language) {
		List<Entry> entries = new ArrayList<>();
		Language current = language;
		for (String rawLine : text.split("\\R")) {
			String line = clean(rawLine);
			Language header = readHeader(line);
			if (header != null) {
				current = header;
			}
			else if (!Titles.normalize(line).isEmpty()) {
				entries.add(parseLine(line, current));
			}
		}
		return entries;
	}

	private static String clean(String rawLine) {
		String line = rawLine.replace('\u00A0', ' ').replaceAll("\\p{Cf}", "").strip();
		line = MESSAGE_PREFIX.matcher(line).replaceFirst("");
		line = EDGES.matcher(line).replaceAll("");
		return NUMBERING.matcher(line).replaceFirst("");
	}

	private static Language readHeader(String line) {
		return switch (Titles.normalize(line)) {
			case "portugues", "pt" -> Language.PT;
			case "ingles", "en" -> Language.EN;
			default -> null;
		};
	}

	static Entry parseLine(String line, Language language) {
		Matcher series = SERIES.matcher(line);
		Integer volumeCount = null;
		String book = line;
		if (series.find()) {
			volumeCount = countVolumes(series.group(1));
			book = series.replaceFirst("").strip();
		}

		// O último traço é o do autor, porque o título também pode ter um: "Ikigai - Nova edição - Héctor García"
		MatchResult separator = SEPARATOR.matcher(book).results().reduce((first, second) -> second).orElse(null);
		if (separator == null || separator.start() == 0 || separator.end() == book.length()) {
			return new Entry(line, book, null, language, volumeCount);
		}
		return new Entry(line, book.substring(0, separator.start()), book.substring(separator.end()), language,
				volumeCount);
	}

	private static int countVolumes(String description) {
		Matcher number = NUMBER.matcher(description);
		if (number.find()) {
			return Integer.parseInt(number.group());
		}
		return description.toLowerCase(Locale.ROOT).contains("trilogia") ? 3 : DEFAULT_VOLUMES;
	}

}
