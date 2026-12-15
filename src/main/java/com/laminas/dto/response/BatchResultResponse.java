package com.laminas.dto.response;

import java.util.List;

/**
 * Resumen de una carga por lote.
 *
 * @param created láminas que no existían antes del lote
 * @param updated láminas que ya existían y cambiaron de cantidad
 */
public record BatchResultResponse(
		Long albumId,
		int received,
		int created,
		int updated,
		int rejected,
		List<BatchRejectionResponse> rejections) {
}
