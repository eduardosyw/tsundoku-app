package com.tsundoku.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tsundoku.model.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

	boolean existsByIsbn(String isbn);

	boolean existsByIsbnAndIdNot(String isbn, Long id);

}
