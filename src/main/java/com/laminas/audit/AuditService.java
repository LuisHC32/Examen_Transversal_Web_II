package com.laminas.audit;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.laminas.dto.response.AuditRecordResponse;
import com.laminas.entity.AuditRecord;
import com.laminas.exception.BusinessRuleException;
import com.laminas.repository.AuditRecordRepository;

/**
 * Guarda la auditoría dentro de la transacción que ya está abierta.
 * No abre una transacción nueva.
 */
@Service
public class AuditService {

	private static final Logger LOG = LoggerFactory.getLogger(AuditService.class);

	private final AuditRecordRepository records;

	public AuditService(AuditRecordRepository records) {
		this.records = records;
	}

	/**
	 * Persiste un registro. Si {@code changes} está vacío no guarda nada:
	 * una actualización sin cambios no deja auditoría.
	 */
	@Transactional
	public void record(AuditAction action, String entityName, Long entityId, String actor, List<AuditChange> changes) {
		if (changes == null || changes.isEmpty()) {
			return;
		}
		AuditRecord record = new AuditRecord();
		record.setAction(action);
		record.setEntityName(entityName);
		record.setEntityId(entityId);
		record.setActor(actor);
		record.setOccurredAt(Instant.now());
		record.setChanges(changes);
		records.save(record);
		LOG.info("Auditoría {} de {} {} por {}", action, entityName, entityId, actor);
	}

	/** Consulta la auditoría. No crea, modifica ni borra registros. */
	@Transactional(readOnly = true)
	public List<AuditRecordResponse> search(String entityName, Long entityId, AuditAction action, Instant from,
			Instant to) {
		if (entityName != null && (!entityName.equals("Album") && !entityName.equals("Sticker") || entityName.isBlank())) {
			throw new BusinessRuleException("La entidad de auditoría debe ser Album o Sticker");
		}
		if (from != null && to != null && from.isAfter(to)) {
			throw new BusinessRuleException("La fecha inicial no puede ser posterior a la fecha final");
		}
		Sort sort = Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"));
		return records.findAll(AuditRecordSpecifications.filter(entityName, entityId, action, from, to), sort).stream()
				.map(AuditRecordResponse::from)
				.toList();
	}
}
