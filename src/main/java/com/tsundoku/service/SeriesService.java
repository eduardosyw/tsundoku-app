package com.tsundoku.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.client.CoverUrlSanitizer;
import com.tsundoku.dto.BookForm;
import com.tsundoku.dto.SeriesEditForm;
import com.tsundoku.dto.SeriesForm;
import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.Series;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@Service
@Transactional(readOnly = true)
public class SeriesService {

	private final SeriesRepository seriesRepository;

	private final BookRepository bookRepository;

	private final BookService bookService;

	public SeriesService(SeriesRepository seriesRepository, BookRepository bookRepository, BookService bookService) {
		this.seriesRepository = seriesRepository;
		this.bookRepository = bookRepository;
		this.bookService = bookService;
	}

	public List<String> findNames() {
		return seriesRepository.findAllNames();
	}

	/** Cadastra todos os volumes em uma única transação: se um deles falhar, nenhum é salvo. */
	@Transactional
	public void create(SeriesForm form) {
		if (seriesRepository.existsByNameIgnoreCase(form.getName())) {
			throw new FieldConflictException("name",
					"Esta série já existe. Para incluir livros nela, abra a série na estante e use “Adicionar volume”");
		}
		for (int i = 0; i < form.getVolumes().size(); i++) {
			BookForm volume = form.getVolumes().get(i);
			volume.setSeriesName(form.getName());
			volume.setAuthor(form.getAuthor());
			volume.setLanguage(form.getLanguage());
			volume.setGenre(form.getGenre());
			try {
				bookService.create(volume);
			}
			catch (FieldConflictException ex) {
				throw ex.nestedIn("volumes[" + i + "]");
			}
		}
	}

	public SeriesEditForm findEditForm(Long id) {
		return SeriesEditForm.from(findById(id));
	}

	@Transactional
	public void update(Long id, SeriesEditForm form) {
		Series series = findById(id);
		// Mudar só maiúsculas encontra a própria série, e isso não é conflito
		seriesRepository.findByNameIgnoreCase(form.getName()).filter(other -> other != series).ifPresent(other -> {
			throw new FieldConflictException("name", "Já existe uma série chamada “" + other.getName() + "”");
		});
		series.setName(form.getName());
		series.setCoverUrl(CoverUrlSanitizer.sanitize(form.getCoverUrl()));
	}

	/** Acrescenta uma linha em branco ao formulário, já com o próximo número. */
	public void addVolume(SeriesForm form) {
		BookForm volume = new BookForm();
		volume.setVolumeNumber(nextNumber(form.getVolumes().stream().map(BookForm::getVolumeNumber)));
		form.getVolumes().add(volume);
	}

	/** Formulário de um novo livro para uma série existente, aproveitando os dados do último volume. */
	public BookForm newVolume(Long seriesId, Language language) {
		Series series = findById(seriesId);
		List<Book> volumes = bookRepository.findBySeriesIdAndLanguageOrderByVolumeNumber(seriesId, language);

		BookForm form = new BookForm();
		form.setSeriesName(series.getName());
		form.setLanguage(language);
		form.setVolumeNumber(nextNumber(volumes.stream().map(Book::getVolumeNumber)));
		if (!volumes.isEmpty()) {
			form.setAuthor(volumes.getLast().getAuthor());
			form.setGenre(volumes.getLast().getGenre());
		}
		return form;
	}

	private Series findById(Long id) {
		return seriesRepository.findById(id).orElseThrow(() -> new SeriesNotFoundException(id));
	}

	private BigDecimal nextNumber(Stream<BigDecimal> numbers) {
		return numbers.filter(Objects::nonNull)
				.max(BigDecimal::compareTo)
				.map(last -> last.setScale(0, RoundingMode.DOWN).add(BigDecimal.ONE))
				.orElse(BigDecimal.ONE);
	}

}
