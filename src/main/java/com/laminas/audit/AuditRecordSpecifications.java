package com.laminas.audit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.laminas.entity.AuditRecord;
import jakarta.persistence.criteria.Predicate;

/** Filtros opcionales de la consulta de auditoría. */
public final class AuditRecordSpecifications {

	private AuditRecordSpecifications() {
	}

	public static Specification<AuditRecord> filter(String entityName, Long entityId, AuditAction action, Instant from,
			Instant to) {
		return (root, query, builder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (entityName != null) {
				predicates.add(builder.equal(root.get("entityName"), entityName));
			}
			if (entityId != null) {
				predicates.add(builder.equal(root.get("entityId"), entityId));
			}
			if (action != null) {
				predicates.add(builder.equal(root.get("action"), action));
			}
			if (from != null) {
				predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), from));
			}
			if (to != null) {
				predicates.add(builder.lessThanOrEqualTo(root.get("occurredAt"), to));
			}
			if (predicates.isEmpty()) {
				return builder.conjunction();
			}
			return builder.and(predicates.toArray(Predicate[]::new));
		};
	}
}
