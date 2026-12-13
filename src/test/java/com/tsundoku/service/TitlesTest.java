package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TitlesTest {

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			memorias do subsolo  | Memórias do Subsolo!                 | true
			Sapiens              | Sapiens: História Breve da Humanidade | true
			Ikigai - Nova edição | ikigai                               | true
			Duna                 | Messias de Duna                      | false
			Duna: Casa Atreides  | Duna: Messias                        | false
			""")
	void comparesTitlesIgnoringDetails(String first, String second, boolean same) {
		assertThat(Titles.areSame(first, second)).isEqualTo(same);
	}

}
