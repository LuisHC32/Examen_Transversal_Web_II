package com.laminas.dto.request;

import java.time.LocalDate;

import com.laminas.entity.AlbumStickerType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Alta y reemplazo de un álbum.
 */
public record AlbumRequest(
		@NotBlank(message = "no debe estar vacío")
		@Size(max = 150, message = "debe tener como máximo 150 caracteres")
		String name,
		@Size(max = 500, message = "debe tener como máximo 500 caracteres")
		String description,
		@Size(max = 255, message = "debe tener como máximo 255 caracteres")
		String coverImageUrl,
		@NotNull(message = "es obligatoria")
		@PastOrPresent(message = "no puede ser una fecha futura")
		LocalDate releaseDate,
		@NotNull(message = "es obligatorio")
		AlbumStickerType stickerType,
		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		@Max(value = 10000, message = "no puede superar 10000")
		Integer totalStickers) {
}
