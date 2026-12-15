package com.laminas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Activa {@code createdAt} y {@code updatedAt}. No es la auditoría de cambios. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
