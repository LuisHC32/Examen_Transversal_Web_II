package com.laminas.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.laminas.entity.Album;

public interface AlbumRepository extends JpaRepository<Album, Long> {

	boolean existsByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
