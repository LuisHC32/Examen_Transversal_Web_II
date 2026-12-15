package com.laminas.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditService;
import com.laminas.dto.response.AuditRecordResponse;

/** Consulta de auditoría. No ofrece alta, modificación ni borrado. */
@RestController
@RequestMapping("/api/v1/audit-records")
public class AuditRecordController {

	private final AuditService audit;

	public AuditRecordController(AuditService audit) {
		this.audit = audit;
	}

	/**
	 * Lista la auditoría, de la más reciente a la más antigua.
	 * Los filtros {@code entityName}, {@code entityId}, {@code action}, {@code from} y {@code to} son opcionales.
	 */
	@GetMapping
	public List<AuditRecordResponse> list(@RequestParam(required = false) String entityName,
			@RequestParam(required = false) Long entityId, @RequestParam(required = false) AuditAction action,
			@RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to) {
		return audit.search(entityName, entityId, action, from, to);
	}
}
