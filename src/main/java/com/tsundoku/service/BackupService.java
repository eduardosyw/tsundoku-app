package com.tsundoku.service;

import java.time.Instant;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tsundoku.dto.Backup;
import com.tsundoku.repository.BookRepository;
import com.tsundoku.repository.SeriesRepository;

@Service
@Transactional(readOnly = true)
public class BackupService {

	private final BookRepository bookRepository;

	private final SeriesRepository seriesRepository;

	public BackupService(BookRepository bookRepository, SeriesRepository seriesRepository) {
		this.bookRepository = bookRepository;
		this.seriesRepository = seriesRepository;
	}

	/** Todos os livros e séries, na ordem da estante. */
	public Backup create() {
		return new Backup(Instant.now(),
				seriesRepository.findAll(Sort.by("name")).stream().map(Backup.SeriesData::from).toList(),
				bookRepository.findForShelf(null, null, null, false).stream().map(Backup.BookData::from).toList());
	}

}
