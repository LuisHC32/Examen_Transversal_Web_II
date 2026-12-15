package com.laminas.dto.response;

import java.time.Instant;

import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;

/** Lámina devuelta por la API. {@code photoUrl} nunca es una ruta del servidor. */
public record StickerResponse(
		Long id,
		Long albumId,
		int number,
		String name,
		StickerType type,
		int quantity,
		boolean hasPhoto,
		String photoUrl,
		Instant createdAt,
		Instant updatedAt) {

	public static StickerResponse from(Sticker sticker) {
		boolean hasPhoto = sticker.getPhotoFileName() != null;
		String photoUrl = hasPhoto ? "/api/v1/stickers/" + sticker.getId() + "/photo" : null;
		return new StickerResponse(sticker.getId(), sticker.getAlbum().getId(), sticker.getNumber(), sticker.getName(),
				sticker.getType(), sticker.getQuantity(), hasPhoto, photoUrl, sticker.getCreatedAt(),
				sticker.getUpdatedAt());
	}
}
