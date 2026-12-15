package com.laminas.dto.response;

/** Lámina repetida. {@code duplicates} es {@code quantity - 1}. */
public record DuplicateStickerResponse(Long stickerId, int number, String name, int quantity, int duplicates) {
}
