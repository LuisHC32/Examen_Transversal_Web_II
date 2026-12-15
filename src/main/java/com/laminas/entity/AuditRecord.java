package com.laminas.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.audit.AuditChangesConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de auditoría. No tiene claves foráneas: sobrevive al borrado físico
 * de álbumes y láminas.
 */
@Entity
@Table(name = "audit_records")
public class AuditRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditAction action;

	@Column(nullable = false, length = 50)
	private String entityName;

	@Column(nullable = false)
	private Long entityId;

	@Column(nullable = false, length = 100)
	private String actor;

	@Column(nullable = false)
	private Instant occurredAt;

	@Convert(converter = AuditChangesConverter.class)
	@Column(nullable = false, columnDefinition = "json")
	private List<AuditChange> changes = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public AuditAction getAction() {
		return action;
	}

	public void setAction(AuditAction action) {
		this.action = action;
	}

	public String getEntityName() {
		return entityName;
	}

	public void setEntityName(String entityName) {
		this.entityName = entityName;
	}

	public Long getEntityId() {
		return entityId;
	}

	public void setEntityId(Long entityId) {
		this.entityId = entityId;
	}

	public String getActor() {
		return actor;
	}

	public void setActor(String actor) {
		this.actor = actor;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

	public void setOccurredAt(Instant occurredAt) {
		this.occurredAt = occurredAt;
	}

	public List<AuditChange> getChanges() {
		return changes;
	}

	public void setChanges(List<AuditChange> changes) {
		this.changes = changes;
	}
}
