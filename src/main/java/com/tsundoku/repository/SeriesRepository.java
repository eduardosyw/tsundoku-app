package com.tsundoku.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.tsundoku.model.Series;

public interface SeriesRepository extends JpaRepository<Series, Long> {

	Optional<Series> findByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCase(String name);

	@Query("select s.name from Series s order by s.name")
	List<String> findAllNames();

}
