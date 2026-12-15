package com.laminas.storage;

/** Bytes de una foto y su tipo de contenido. */
public record StoredPhoto(byte[] content, String contentType) {
}
