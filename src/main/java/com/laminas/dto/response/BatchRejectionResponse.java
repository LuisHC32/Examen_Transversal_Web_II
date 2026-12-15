package com.laminas.dto.response;

/** Elemento rechazado de una carga por lote. {@code index} empieza en 0. */
public record BatchRejectionResponse(int index, Integer number, String reason) {
}
