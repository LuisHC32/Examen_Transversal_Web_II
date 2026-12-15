package com.laminas.audit;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Convierte la lista de cambios a la columna JSON de MySQL y de vuelta.
 * Hibernate 7.2.25 (Spring Boot 4.0.10) mapea JSON con Jackson 2.
 */
@Converter
public class AuditChangesConverter implements AttributeConverter<List<AuditChange>, String> {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final TypeReference<List<AuditChange>> TYPE = new TypeReference<>() {
	};

	@Override
	public String convertToDatabaseColumn(List<AuditChange> changes) {
		if (changes == null) {
			return null;
		}
		try {
			return MAPPER.writeValueAsString(changes);
		}
		catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("No se pudo serializar la auditoría", exception);
		}
	}

	@Override
	public List<AuditChange> convertToEntityAttribute(String json) {
		if (json == null || json.isBlank()) {
			return new ArrayList<>();
		}
		try {
			List<AuditChange> changes = MAPPER.readValue(json, TYPE);
			return changes == null ? new ArrayList<>() : new ArrayList<>(changes);
		}
		catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("No se pudo leer la auditoría", exception);
		}
	}
}
