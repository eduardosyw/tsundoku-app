package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.tsundoku.dto.Backup;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@ExtendWith(MockitoExtension.class)
class BackupServiceTest {

	/** Identificador e datas de controle do banco. */
	private static final Set<String> INTERNAL_FIELDS = Set.of("id", "createdAt", "updatedAt");

	@Mock
	private BookRepository bookRepository;

	@Mock
	private SeriesRepository seriesRepository;

	@InjectMocks
	private BackupService service;

	@Test
	void includesEverySeriesAndBook() {
		Series series = new Series("Duna");
		series.setCoverUrl("https://capas.example/duna.jpg");
		Book volume = book("Messias de Duna");
		volume.setSeries(series, new BigDecimal("2"));
		volume.setQueuePosition(1);
		when(seriesRepository.findAll(any(Sort.class))).thenReturn(List.of(series));
		when(bookRepository.findForShelf(null, null, null, false)).thenReturn(List.of(book("Emma"), volume));

		Backup backup = service.create();

		assertThat(backup.series()).containsExactly(new Backup.SeriesData("Duna", "https://capas.example/duna.jpg"));
		assertThat(backup.books()).extracting(Backup.BookData::title).containsExactly("Emma", "Messias de Duna");
		assertThat(backup.books()).extracting(Backup.BookData::series).containsExactly(null, "Duna");
		assertThat(backup.books().getLast().volumeNumber()).isEqualByComparingTo("2");
		assertThat(backup.books().getLast().queuePosition()).isEqualTo(1);
	}

	/** Falha quando alguém cria um campo novo e esquece de incluí-lo no backup. */
	@Test
	void coversEveryFieldOfTheEntities() {
		assertThat(componentsOf(Backup.BookData.class)).containsAll(fieldsOf(Book.class));
		assertThat(componentsOf(Backup.SeriesData.class)).containsAll(fieldsOf(Series.class));
	}

	private List<String> fieldsOf(Class<?> entity) {
		return Arrays.stream(entity.getDeclaredFields()).map(Field::getName).filter(name -> !INTERNAL_FIELDS.contains(name))
				.toList();
	}

	private List<String> componentsOf(Class<?> data) {
		return Arrays.stream(data.getRecordComponents()).map(RecordComponent::getName).toList();
	}

	private Book book(String title) {
		Book book = new Book();
		book.setTitle(title);
		book.setLanguage(Language.PT);
		book.setStatus(ReadingStatus.QUERO_LER);
		return book;
	}

}
