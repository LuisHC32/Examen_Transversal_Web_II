package com.laminas.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class AuditChangesConverterTest {

	private final AuditChangesConverter converter = new AuditChangesConverter();

	@Test
	void roundTripsChangesKeepingNumbersAndNulls() {
		List<AuditChange> changes = List.of(new AuditChange("quantity", null, 3),
				new AuditChange("name", "Jugador 5", null));

		List<AuditChange> restored = converter.convertToEntityAttribute(converter.convertToDatabaseColumn(changes));

		assertThat(restored).containsExactly(new AuditChange("quantity", null, 3),
				new AuditChange("name", "Jugador 5", null));
	}

	@Test
	void readsBlankJsonAsAnEmptyList() {
		assertThat(converter.convertToEntityAttribute("  ")).isEmpty();
		assertThat(converter.convertToDatabaseColumn(null)).isNull();
	}
}
