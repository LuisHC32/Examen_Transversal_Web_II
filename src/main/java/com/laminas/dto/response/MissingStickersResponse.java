package com.laminas.dto.response;

import java.util.List;

/** Láminas faltantes de un álbum, del número 1 al total. */
public record MissingStickersResponse(
		Long albumId,
		int totalStickers,
		int missingCount,
		List<MissingStickerResponse> missing) {
}
