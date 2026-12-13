package com.tsundoku.repository;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tsundoku.model.Book;
import com.tsundoku.model.ReadingStatus;

public interface BookRepository extends JpaRepository<Book, Long> {

	List<Book> findByStatus(ReadingStatus status, Sort sort);

	boolean existsByIsbn(String isbn);

	boolean existsByIsbnAndIdNot(String isbn, Long id);

}
