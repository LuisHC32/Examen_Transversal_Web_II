package com.laminas.exception;

/** Los datos no cumplen una regla de negocio. Se responde 400. */
public class BusinessRuleException extends RuntimeException {

	public BusinessRuleException(String message) {
		super(message);
	}
}
