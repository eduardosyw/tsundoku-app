package com.tsundoku.service;

import java.text.Normalizer;
import java.util.Locale;

/** Comparação de títulos digitados à mão, sem depender de acento, maiúscula, pontuação ou subtítulo. */
final class Titles {

	private Titles() {
	}

	/** "Memórias do Subsolo!" vira "memorias do subsolo". */
	static String normalize(String title) {
		return Normalizer.normalize(title, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^\\p{L}\\p{N}]+", " ")
				.strip();
	}

	/** "Sapiens" e "Sapiens: Uma breve história" são o mesmo livro; "Duna: Casa Atreides" e "Duna: Messias", não. */
	static boolean areSame(String first, String second) {
		String a = normalize(first);
		String b = normalize(second);
		return a.equals(b) || a.equals(withoutSubtitle(second)) || b.equals(withoutSubtitle(first));
	}

	/** Para achar "Sapiens: Uma breve história da humanidade" digitando só "sapiens uma breve história". */
	static boolean startsWith(String title, String beginning) {
		return (normalize(title) + " ").startsWith(normalize(beginning) + " ");
	}

	private static String withoutSubtitle(String title) {
		return normalize(title.split(":|\\s[-–—]\\s", 2)[0]);
	}

}
