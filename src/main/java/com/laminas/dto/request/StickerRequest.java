package com.laminas.dto.request;

import com.laminas.entity.StickerType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Alta y reemplazo de una lámina. En una actualización, {@code quantity}
 * ausente conserva la cantidad actual.
 */
public record StickerRequest(
		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Integer number,
		@NotBlank(message = "no debe estar vacío")
		@Size(max = 150, message = "debe tener como máximo 150 caracteres")
		String name,
		@NotNull(message = "es obligatorio")
		StickerType type,
		@PositiveOrZero(message = "no puede ser negativa")
		@Max(value = 999, message = "no puede superar 999")
		Integer quantity) {
}
