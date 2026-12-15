package com.laminas.dto.request;

import com.laminas.entity.StickerType;
import jakarta.validation.constraints.Max;

/**
 * Elemento de una carga por lote. El tope de cantidad está declarado aquí.
 * El servicio lo aplica por elemento, también al sumar, y rechaza solo ese
 * elemento: la lista no se valida en cascada para no convertir el lote en un 400.
 */
public record StickerBatchItem(
		Integer number,
		String name,
		StickerType type,
		@Max(value = 999, message = "no puede superar 999") Integer quantity) {
}
