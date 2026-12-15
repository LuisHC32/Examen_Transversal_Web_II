package com.laminas.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;

public interface StickerRepository extends JpaRepository<Sticker, Long> {

	List<Sticker> findByAlbumIdOrderByNumberAsc(Long albumId);

	Optional<Sticker> findByAlbumIdAndNumber(Long albumId, int number);

	boolean existsByAlbumIdAndNumber(Long albumId, int number);

	boolean existsByAlbumIdAndNumberAndIdNot(Long albumId, int number, Long id);

	List<Sticker> findByAlbumIdAndNumberIn(Long albumId, Collection<Integer> numbers);

	List<Sticker> findByAlbumIdAndQuantityGreaterThanOrderByNumberAsc(Long albumId, int quantity);

	boolean existsByAlbumIdAndTypeNot(Long albumId, StickerType type);

	@Query("select coalesce(max(s.number), 0) from Sticker s where s.album.id = :albumId")
	int findMaxNumberByAlbumId(@Param("albumId") Long albumId);
}
