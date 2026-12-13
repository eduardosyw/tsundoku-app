package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.SeriesEditForm;
import com.tsundoku.dto.SeriesForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@ExtendWith(MockitoExtension.class)
class SeriesServiceTest {

	@Mock
	private SeriesRepository seriesRepository;

	@Mock
	private BookRepository bookRepository;

	@Mock
	private BookService bookService;

	@InjectMocks
	private SeriesService service;

	@Test
	void createSavesEveryVolumeWithTheSharedData() {
		SeriesForm form = seriesForm("1", "2");

		service.create(form);

		assertThat(form.getVolumes()).allSatisfy(volume -> {
			assertThat(volume.getSeriesName()).isEqualTo("Duna");
			assertThat(volume.getAuthor()).isEqualTo("Frank Herbert");
			assertThat(volume.getLanguage()).isEqualTo(Language.EN);
			assertThat(volume.getGenre()).isEqualTo("Ficção científica");
			verify(bookService).create(volume);
		});
	}

	@Test
	void createRejectsNameAlreadyInUse() {
		when(seriesRepository.existsByNameIgnoreCase("Duna")).thenReturn(true);

		assertThatThrownBy(() -> service.create(seriesForm("1")))
				.isInstanceOfSatisfying(FieldConflictException.class, ex -> assertThat(ex.getField()).isEqualTo("name"));
		verify(bookService, never()).create(any());
	}

	@Test
	void createPointsToTheVolumeWithConflict() {
		SeriesForm form = seriesForm("1", "1");
		when(bookService.create(any())).thenReturn(new Book())
				.thenThrow(new FieldConflictException("volumeNumber", "Volume repetido"));

		assertThatThrownBy(() -> service.create(form))
				.isInstanceOfSatisfying(FieldConflictException.class,
						ex -> assertThat(ex.getField()).isEqualTo("volumes[1].volumeNumber"))
				.hasMessage("Volume repetido");
	}

	@Test
	void addVolumeContinuesFromTheHighestNumber() {
		SeriesForm form = seriesForm("3", "1.5", null);

		service.addVolume(form);

		assertThat(form.getVolumes()).hasSize(4);
		assertThat(form.getVolumes().getLast().getVolumeNumber()).isEqualByComparingTo("4");
	}

	@Test
	void addVolumeStartsAtOne() {
		SeriesForm form = new SeriesForm();

		service.addVolume(form);

		assertThat(form.getVolumes().getFirst().getVolumeNumber()).isEqualByComparingTo("1");
	}

	@Test
	void newVolumeReusesDataFromTheLastVolume() {
		Series series = new Series("Duna");
		Book last = new Book();
		last.setAuthor("Frank Herbert");
		last.setGenre("Ficção científica");
		last.setSeries(series, new BigDecimal("2.5"));
		when(seriesRepository.findById(1L)).thenReturn(Optional.of(series));
		when(bookRepository.findBySeriesIdAndLanguageOrderByVolumeNumber(1L, Language.EN)).thenReturn(List.of(last));

		BookForm form = service.newVolume(1L, Language.EN);

		assertThat(form.getSeriesName()).isEqualTo("Duna");
		assertThat(form.getLanguage()).isEqualTo(Language.EN);
		assertThat(form.getAuthor()).isEqualTo("Frank Herbert");
		assertThat(form.getGenre()).isEqualTo("Ficção científica");
		assertThat(form.getVolumeNumber()).isEqualByComparingTo("3");
	}

	@Test
	void newVolumeFailsWhenSeriesDoesNotExist() {
		when(seriesRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.newVolume(99L, Language.PT)).isInstanceOf(SeriesNotFoundException.class);
	}

	@Test
	void updateRenamesAndSanitizesTheCover() {
		Series series = new Series("duna");
		when(seriesRepository.findById(1L)).thenReturn(Optional.of(series));
		when(seriesRepository.findByNameIgnoreCase("Duna")).thenReturn(Optional.of(series));

		service.update(1L, editForm("Duna", "http://books.google.com/books/content?id=1&edge=curl"));

		assertThat(series.getName()).isEqualTo("Duna");
		assertThat(series.getCoverUrl()).isEqualTo("https://books.google.com/books/content?id=1&fife=w600");
	}

	@Test
	void updateWithoutCoverGoesBackToTheVolumeCovers() {
		Series series = new Series("Duna");
		series.setCoverUrl("https://capas.example/duna.jpg");
		when(seriesRepository.findById(1L)).thenReturn(Optional.of(series));

		service.update(1L, editForm("Duna", null));

		assertThat(series.getCoverUrl()).isNull();
	}

	@Test
	void updateRejectsTheNameOfAnotherSeries() {
		Series series = new Series("Duna");
		when(seriesRepository.findById(1L)).thenReturn(Optional.of(series));
		when(seriesRepository.findByNameIgnoreCase("fundação")).thenReturn(Optional.of(new Series("Fundação")));

		assertThatThrownBy(() -> service.update(1L, editForm("fundação", null)))
				.isInstanceOfSatisfying(FieldConflictException.class, ex -> assertThat(ex.getField()).isEqualTo("name"))
				.hasMessageContaining("Fundação");
		assertThat(series.getName()).isEqualTo("Duna");
	}

	private SeriesEditForm editForm(String name, String coverUrl) {
		SeriesEditForm form = new SeriesEditForm();
		form.setName(name);
		form.setCoverUrl(coverUrl);
		return form;
	}

	private SeriesForm seriesForm(String... volumeNumbers) {
		SeriesForm form = new SeriesForm();
		form.setName("Duna");
		form.setAuthor("Frank Herbert");
		form.setLanguage(Language.EN);
		form.setGenre("Ficção científica");
		for (String number : volumeNumbers) {
			BookForm volume = new BookForm();
			volume.setVolumeNumber(number == null ? null : new BigDecimal(number));
			form.getVolumes().add(volume);
		}
		return form;
	}

}
