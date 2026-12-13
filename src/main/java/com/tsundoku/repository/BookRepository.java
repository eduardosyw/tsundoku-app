package com.tsundoku.repository;

import java.math.BigDecimal;
import java.util.Collection;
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
	 * "join fetch" traz as séries na mesma consulta. Um filtro nulo não filtra nada.
	 */
	@Query("""
			select b from Book b left join fetch b.series s
			where (:status is null or b.status = :status)
			and (:language is null or b.language = :language)
			and (:genre is null or b.genre = :genre)
			and (:withoutGenre = false or b.genre is null)
			order by coalesce(s.name, b.title), b.volumeNumber nulls last, b.title
			""")
	List<Book> findForShelf(ReadingStatus status, Language language, String genre, boolean withoutGenre);

	@Query("select distinct b.genre from Book b where b.genre is not null order by b.genre")
	List<String> findGenres();

	@Query("""
			select b from Book b
			where b.status = LIDO
			order by b.finishedYear desc nulls last, b.finishedOn desc nulls last, b.title
			""")
	List<Book> findFinished();

	List<Book> findBySeriesNotNullAndStatusIn(Collection<ReadingStatus> statuses);

	List<Book> findByQueuePositionNotNullOrderByQueuePosition();

	List<Book> findBySeriesIdAndLanguageOrderByVolumeNumber(Long seriesId, Language language);

	Optional<Book> findBySeriesIdAndLanguageAndVolumeNumber(Long seriesId, Language language, BigDecimal volumeNumber);

	Optional<Book> findByIsbn(String isbn);

	boolean existsBySeriesId(Long seriesId);

}
