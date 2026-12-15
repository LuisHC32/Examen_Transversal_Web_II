package com.laminas.dto.response;

import java.util.List;

/**
 * Láminas repetidas de un álbum.
 *
 * @param duplicateTypes cantidad de números distintos con repetidas
 * @param totalDuplicates suma de las copias sobrantes
 */
public record DuplicateStickersResponse(
		Long albumId,
		int duplicateTypes,
		int totalDuplicates,
		List<DuplicateStickerResponse> duplicates) {
}
