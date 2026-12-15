package com.laminas.audit;

/**
 * Un campo modificado.
 *
 * @param field nombre del campo
 * @param before valor anterior; {@code null} en una creación
 * @param after valor nuevo; {@code null} en una eliminación
 */
public record AuditChange(String field, Object before, Object after) {
}
