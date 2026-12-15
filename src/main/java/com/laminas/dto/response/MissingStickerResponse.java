package com.laminas.dto.response;

/** Número faltante. {@code name} es nulo si ese número no tiene registro. */
public record MissingStickerResponse(int number, String name) {
}
