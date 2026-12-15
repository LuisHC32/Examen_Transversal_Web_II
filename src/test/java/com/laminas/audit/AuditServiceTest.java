package com.laminas.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.laminas.entity.AuditRecord;
import com.laminas.exception.BusinessRuleException;
import com.laminas.repository.AuditRecordRepository;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

	@Mock
	private AuditRecordRepository records;

	@InjectMocks
	private AuditService audit;

	@Test
	void createStoresEveryChangeWithANullBefore() {
		List<AuditChange> changes = List.of(new AuditChange("name", null, "Mundial"));

		audit.record(AuditAction.CREATE, "Album", 4L, "luis", changes);

		ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
		verify(records).save(captor.capture());
		AuditRecord saved = captor.getValue();
		assertThat(saved.getAction()).isEqualTo(AuditAction.CREATE);
		assertThat(saved.getEntityName()).isEqualTo("Album");
		assertThat(saved.getEntityId()).isEqualTo(4L);
		assertThat(saved.getActor()).isEqualTo("luis");
		assertThat(saved.getOccurredAt()).isNotNull();
		assertThat(saved.getChanges()).containsExactly(new AuditChange("name", null, "Mundial"));
	}

	@Test
	void updateStoresOnlyTheCapturedChanges() {
		audit.record(AuditAction.UPDATE, "Sticker", 3L, "system",
				List.of(new AuditChange("quantity", 2, 3)));

		ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
		verify(records).save(captor.capture());
		assertThat(captor.getValue().getChanges()).containsExactly(new AuditChange("quantity", 2, 3));
	}

	@Test
	void doesNotStoreAnUpdateWithoutChanges() {
		audit.record(AuditAction.UPDATE, "Album", 4L, "system", List.of());

		verify(records, never()).save(any());
	}

	@Test
	void deleteStoresChangesWithANullAfter() {
		audit.record(AuditAction.DELETE, "Sticker", 9L, "ana", List.of(new AuditChange("name", "Uno", null)));

		ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
		verify(records).save(captor.capture());
		assertThat(captor.getValue().getAction()).isEqualTo(AuditAction.DELETE);
		assertThat(captor.getValue().getChanges().getFirst().after()).isNull();
	}

	@Test
	void rejectsAnUnknownEntityAndAnInvertedDateRange() {
		assertThatThrownBy(() -> audit.search("User", null, null, null, null)).isInstanceOf(BusinessRuleException.class);
		Instant from = Instant.parse("2026-12-02T00:00:00Z");
		Instant to = Instant.parse("2026-12-01T00:00:00Z");
		assertThatThrownBy(() -> audit.search(null, null, null, from, to)).isInstanceOf(BusinessRuleException.class);
		verify(records, never()).findAll(any(Specification.class), any(Sort.class));
	}
}
