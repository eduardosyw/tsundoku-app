package com.tsundoku.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tsundoku.dto.ImportForm;
import com.tsundoku.dto.ImportItem;
import com.tsundoku.dto.ImportSeries;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;
import com.tsundoku.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class ImportServiceTest {

	@Mock
	private BookRepository bookRepository;

	@Mock
	private BookService bookService;

	@Mock
	private SeriesService seriesService;

	@InjectMocks
	private ImportService service;

	@Test
	void previewUnchecksBooksAlreadyOnTheShelf() {
		Book onShelf = new Book();
		onShelf.setTitle("Sapiens: História Breve da Humanidade");
		onShelf.setLanguage(Language.PT);
		onShelf.setStatus(ReadingStatus.LIDO);
		when(bookRepository.findForShelf(null)).thenReturn(List.of(onShelf));

		List<ImportItem> items = service.preview("sapiens\no andar do bêbado\nEN:\nSapiens", Language.PT).getItems();

		assertThat(items).extracting(ImportItem::isSelected).containsExactly(false, true, true);
		assertThat(items.getFirst().getNotice())
				.isEqualTo("Já está na estante: “Sapiens: História Breve da Humanidade” (Lido).");
	}

	@Test
	void previewUnchecksTheSecondTimeABookAppearsInTheList() {
		List<ImportItem> items = service.preview("Duna - Frank Herbert\nduna", Language.PT).getItems();

		assertThat(items).extracting(ImportItem::isSelected).containsExactly(true, false);
		assertThat(items.getLast().getNotice()).isEqualTo("Repetido na lista.");
	}

	@Test
	void previewSeparatesSeriesAndTellsWhichOnesExist() {
		when(seriesService.findNames()).thenReturn(List.of("Red Rising"));

		ImportForm form = service.preview("red rising (trilogia)\nmistborn segunda era (série de 4 livros)", Language.PT);

		assertThat(form.getItems()).isEmpty();
		assertThat(form.getSeries()).extracting(ImportSeries::isOnShelf).containsExactly(true, false);
		assertThat(form.getSeries().getLast().getVolumeCount()).isEqualTo(4);
	}

	@Test
	void saveCreatesOnlyTheSelectedBooksAsWishlist() {
		ImportForm form = service.preview("Duna\nIracema", Language.PT);
		form.getItems().getFirst().setSelected(false);

		assertThat(service.save(form)).isEqualTo(1);

		verify(bookService).create(form.getItems().getLast().getBook());
		verify(bookService, never()).create(form.getItems().getFirst().getBook());
		assertThat(form.getItems().getLast().getBook().getStatus()).isEqualTo(ReadingStatus.QUERO_LER);
	}

	@Test
	void savePointsToTheLineWithTheConflict() {
		ImportForm form = service.preview("Duna", Language.PT);
		when(bookService.create(any())).thenThrow(new FieldConflictException("isbn", "Já existe um livro com este ISBN"));

		assertThatThrownBy(() -> service.save(form)).isInstanceOfSatisfying(FieldConflictException.class,
				ex -> assertThat(ex.getField()).isEqualTo("items[0].book.isbn"));
	}

}
