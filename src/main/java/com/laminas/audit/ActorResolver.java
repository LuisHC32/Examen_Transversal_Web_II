package com.laminas.audit;

import org.springframework.stereotype.Component;

/**
 * Lee el header {@code X-User}. No autentica: solo identifica al actor
 * de la auditoría. Si falta o está en blanco, el actor es {@code system}.
 */
@Component
public class ActorResolver {

	public static final int MAX_LENGTH = 100;

	public String resolve(String header) {
		if (header == null || header.isBlank()) {
			return "system";
		}
		String actor = header.trim();
		if (actor.length() <= MAX_LENGTH) {
			return actor;
		}
		return actor.substring(0, MAX_LENGTH);
	}
}
