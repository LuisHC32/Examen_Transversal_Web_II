package com.laminas.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.laminas.dto.request.AlbumRequest;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.AuditRecord;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.AuditRecordRepository;
import com.laminas.service.AlbumService;
import com.laminas.support.RequiresMysql;

@SpringBootTest
@RequiresMysql
class AuditRollbackIntegrationTest {

	@Autowired
	private AlbumService albums;

	@Autowired
	private AlbumRepository albumRepository;

	@MockitoSpyBean
	private AuditRecordRepository auditRecords;

	@Test
	void aFailedAuditRollsBackTheAlbum() {
		doThrow(new IllegalStateException("fallo de auditoría")).when(auditRecords).save(any(AuditRecord.class));
		String name = "rollback-" + UUID.randomUUID();

		assertThatThrownBy(() -> albums.create(
				new AlbumRequest(name, null, null, LocalDate.of(2020, 1, 1), AlbumStickerType.MIXED, 5), "ana"))
				.isInstanceOf(IllegalStateException.class);

		assertThat(albumRepository.existsByNameIgnoreCase(name)).isFalse();
	}
}
