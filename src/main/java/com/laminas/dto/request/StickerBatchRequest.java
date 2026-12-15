package com.laminas.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de la carga por lote. Como máximo 500 elementos. */
public record StickerBatchRequest(
		@NotNull(message = "es obligatorio")
		@NotEmpty(message = "no puede estar vacío")
		@Size(max = 500, message = "no puede superar 500 elementos")
		List<StickerBatchItem> stickers) {
}
