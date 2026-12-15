package com.laminas.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditRecordSpecifications;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.AlbumRequest;
import com.laminas.dto.response.AlbumResponse;
import com.laminas.entity.AlbumStickerType;
import com.laminas.exception.BusinessRuleException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.AuditRecordRepository;
import com.laminas.service.AlbumService;
import com.laminas.support.RequiresMysql;

@SpringBootTest
@RequiresMysql
class AuditQueryIntegrationTest {

	@Autowired
	private AlbumService albums;

	@Autowired
	private AlbumRepository albumRepository;

	@Autowired
	private AuditService audit;

	@Autowired
	private AuditRecordRepository records;

	@Test
	void filtersByEntityActionAndDateRange() {
		AlbumResponse album = albums.create(new AlbumRequest("audit-" + UUID.randomUUID(), null, null,
				LocalDate.of(2020, 1, 1), AlbumStickerType.MIXED, 5), "luis");
		try {
			var found = audit.search("Album", album.id(), AuditAction.CREATE, null, null);
			assertThat(found).singleElement().satisfies(record -> {
				assertThat(record.actor()).isEqualTo("luis");
				assertThat(record.changes()).allMatch(change -> change.before() == null);
			});
			assertThat(audit.search("Album", album.id(), AuditAction.CREATE, Instant.now().plusSeconds(3600), null)).isEmpty();
			assertThatThrownBy(() -> audit.search(null, null, null, Instant.parse("2026-12-02T00:00:00Z"),
					Instant.parse("2026-12-01T00:00:00Z"))).isInstanceOf(BusinessRuleException.class);
		}
		finally {
			albumRepository.deleteById(album.id());
			records.deleteAll(records.findAll(AuditRecordSpecifications.filter("Album", album.id(), null, null, null)));
		}
	}
}
