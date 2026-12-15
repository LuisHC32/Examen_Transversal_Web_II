package com.laminas.exception;

/** La foto supera 5 MB. Se responde 413. */
public class PhotoTooLargeException extends RuntimeException {

	public PhotoTooLargeException(String message) {
		super(message);
	}
}
