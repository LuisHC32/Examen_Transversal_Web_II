package com.laminas.exception;

/** El archivo no es una imagen JPG o PNG. Se responde 415. */
public class UnsupportedPhotoException extends RuntimeException {

	public UnsupportedPhotoException(String message) {
		super(message);
	}
}
