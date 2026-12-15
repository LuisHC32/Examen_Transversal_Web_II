package com.laminas.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.laminas.audit.AuditService;
import com.laminas.dto.request.AlbumRequest;
import com.laminas.dto.request.StickerBatchItem;
import com.laminas.dto.request.StickerBatchRequest;
import com.laminas.dto.response.AlbumResponse;
import com.laminas.entity.AlbumStickerType;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.service.AlbumService;
import com.laminas.service.StickerCollectionService;
import com.laminas.support.RequiresMysql;

@SpringBootTest
@RequiresMysql
class BatchIntegrationTest {

	@Autowired
	private AlbumService albums;

	@Autowired
	private AlbumRepository albumRepository;

	@Autowired
	private StickerCollectionService collections;

	@Autowired
	private StickerRepository stickers;

	@MockitoSpyBean
	private AuditService audit;

	@Test
	void aFailureMidBatchLeavesNoPartialStickers() {
		AlbumResponse album = albums.create(new AlbumRequest("lote-" + UUID.randomUUID(), null, null, LocalDate.of(2020, 1, 1),
				AlbumStickerType.MIXED, 10), "ana");
		AtomicInteger calls = new AtomicInteger();
		try {
			doAnswer(invocation -> {
				if (calls.incrementAndGet() == 2) {
					throw new IllegalStateException("corte");
				}
				return invocation.callRealMethod();
			}).when(audit).record(any(), any(), any(), any(), any());

			assertThatThrownBy(() -> collections.addBatch(album.id(), new StickerBatchRequest(List.of(
					new StickerBatchItem(1, null, null, null), new StickerBatchItem(2, null, null, null))), "ana"))
					.isInstanceOf(IllegalStateException.class);

			assertThat(stickers.findByAlbumIdOrderByNumberAsc(album.id())).isEmpty();
		}
		finally {
			albumRepository.deleteById(album.id());
		}
	}
}
