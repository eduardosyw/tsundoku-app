package com.tsundoku.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.tsundoku.model.Book;
import com.tsundoku.model.Language;
import com.tsundoku.model.ReadingStatus;

public interface BookRepository extends JpaRepository<Book, Long> {

	/**
	 * Livros na ordem da estante: as séries entram na ordem alfabética pelo nome e seus volumes pelo número. O
	 * "join fetch" traz as séries na mesma consulta. Sem status, traz todos os livros.
	 */
	@Query("""
			select b from Book b left join fetch b.series s
			where :status is null or b.status = :status
			order by coalesce(s.name, b.title), b.volumeNumber nulls last, b.title
			""")
	List<Book> findForShelf(ReadingStatus status);

	@Query("""
			select b from Book b
			where b.status = LIDO
			order by b.finishedOn desc nulls last, b.title
			""")
	List<Book> findFinished();

	List<Book> findBySeriesIdAndLanguageOrderByVolumeNumber(Long seriesId, Language language);

	Optional<Book> findBySeriesIdAndLanguageAndVolumeNumber(Long seriesId, Language language, BigDecimal volumeNumber);

	Optional<Book> findByIsbn(String isbn);

	boolean existsBySeriesId(Long seriesId);

}
