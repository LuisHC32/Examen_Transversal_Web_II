package com.laminas.exception;

/** La operación choca con un registro existente. Se responde 409. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
