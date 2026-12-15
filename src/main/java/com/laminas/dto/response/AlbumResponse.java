package com.laminas.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;

/** Álbum devuelto por la API. */
public record AlbumResponse(
		Long id,
		String name,
		String description,
		String coverImageUrl,
		LocalDate releaseDate,
		AlbumStickerType stickerType,
		int totalStickers,
		Instant createdAt,
		Instant updatedAt) {

	public static AlbumResponse from(Album album) {
		return new AlbumResponse(album.getId(), album.getName(), album.getDescription(), album.getCoverImageUrl(),
				album.getReleaseDate(), album.getStickerType(), album.getTotalStickers(), album.getCreatedAt(),
				album.getUpdatedAt());
	}
}
