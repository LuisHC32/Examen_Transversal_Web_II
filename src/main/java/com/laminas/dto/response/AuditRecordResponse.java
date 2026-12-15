package com.laminas.dto.response;

import java.time.Instant;
import java.util.List;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.entity.AuditRecord;

/** Registro de auditoría consultable. No permite escritura. */
public record AuditRecordResponse(
		Long id,
		AuditAction action,
		String entityName,
		Long entityId,
		String actor,
		Instant occurredAt,
		List<AuditChange> changes) {

	public static AuditRecordResponse from(AuditRecord record) {
		return new AuditRecordResponse(record.getId(), record.getAction(), record.getEntityName(), record.getEntityId(),
				record.getActor(), record.getOccurredAt(), List.copyOf(record.getChanges()));
	}
}
