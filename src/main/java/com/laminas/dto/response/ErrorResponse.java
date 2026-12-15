package com.laminas.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Cuerpo único de error de la API.
 *
 * @param timestamp instante UTC
 * @param status código HTTP
 * @param error razón HTTP, en inglés
 * @param message explicación en español
 * @param path ruta pedida
 * @param details mensajes por campo; vacío si no aplica
 */
public record ErrorResponse(
		Instant timestamp,
		int status,
		String error,
		String message,
		String path,
		List<String> details) {
}
