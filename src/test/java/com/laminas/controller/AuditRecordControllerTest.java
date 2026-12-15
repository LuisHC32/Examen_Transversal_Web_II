package com.laminas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.audit.AuditService;
import com.laminas.dto.response.AuditRecordResponse;
import com.laminas.exception.ApiExceptionHandler;
import com.laminas.exception.BusinessRuleException;

@WebMvcTest(controllers = AuditRecordController.class)
@Import(ApiExceptionHandler.class)
class AuditRecordControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private AuditService audit;

	@Test
	void filtersAndReturnsChanges() throws Exception {
		when(audit.search(eq("Album"), eq(4L), eq(AuditAction.CREATE), isNull(), isNull())).thenReturn(List.of(
				new AuditRecordResponse(1L, AuditAction.CREATE, "Album", 4L, "luis", Instant.parse("2026-01-01T00:00:00Z"),
						List.of(new AuditChange("name", null, "Mundial")))));

		mvc.perform(get("/api/v1/audit-records").param("entityName", "Album").param("entityId", "4").param("action", "CREATE")
				.accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk()).andExpect(jsonPath("$[0].actor").value("luis"))
				.andExpect(jsonPath("$[0].changes[0].field").value("name"));
	}

	@Test
	void rejectsAnUnknownActionAndAnInvertedRange() throws Exception {
		when(audit.search(isNull(), isNull(), isNull(), any(), any()))
				.thenThrow(new BusinessRuleException("La fecha inicial no puede ser posterior a la fecha final"));

		mvc.perform(get("/api/v1/audit-records").param("action", "XYZ")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/audit-records").param("from", "2026-12-02T00:00:00Z").param("to", "2026-12-01T00:00:00Z"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("La fecha inicial no puede ser posterior a la fecha final"));
	}
}
