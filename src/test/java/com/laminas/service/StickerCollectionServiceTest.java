package com.laminas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.StickerBatchItem;
import com.laminas.dto.request.StickerBatchRequest;
import com.laminas.dto.response.BatchResultResponse;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;

@ExtendWith(MockitoExtension.class)
class StickerCollectionServiceTest {

	@Mock
	private AlbumRepository albums;

	@Mock
	private StickerRepository stickers;

	@Mock
	private AuditService audit;

	private StickerCollectionService service;

	private final Map<Integer, Sticker> stored = new HashMap<>();

	@BeforeEach
	void setUp() {
		service = new StickerCollectionService(albums, stickers, audit);
		lenient().when(albums.findById(1L)).thenReturn(Optional.of(album(AlbumStickerType.MIXED)));
		lenient().when(stickers.findByAlbumIdAndNumberIn(eq(1L), any())).thenAnswer(invocation -> {
			Collection<Integer> numbers = invocation.getArgument(1);
			return stored.values().stream().filter(sticker -> numbers.contains(sticker.getNumber())).toList();
		});
		lenient().when(stickers.save(any(Sticker.class))).thenAnswer(invocation -> {
			Sticker sticker = invocation.getArgument(0);
			if (sticker.getId() == null) {
				sticker.setId((long) sticker.getNumber());
			}
			stored.put(sticker.getNumber(), sticker);
			return sticker;
		});
	}

	@Test
	void batchCreatesThenAddsQuantityAndRejectsTheRestOfTheDocumentedExample() {
		BatchResultResponse result = service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(5, "Jugador 5", StickerType.NORMAL, 2),
				new StickerBatchItem(5, null, null, null),
				new StickerBatchItem(7, null, null, null),
				new StickerBatchItem(25, null, null, null))), "ana");

		assertThat(result.received()).isEqualTo(4);
		assertThat(result.created()).isEqualTo(2);
		assertThat(result.updated()).isZero();
		assertThat(result.rejected()).isEqualTo(1);
		assertThat(result.rejections()).singleElement().satisfies(rejection -> {
			assertThat(rejection.index()).isEqualTo(3);
			assertThat(rejection.number()).isEqualTo(25);
			assertThat(rejection.reason()).contains("1..20");
		});
		assertThat(stored.get(5).getQuantity()).isEqualTo(3);
		assertThat(stored.get(5).getName()).isEqualTo("Jugador 5");
		assertThat(stored.get(7).getName()).isEqualTo("Lámina 7");
		assertThat(stored.get(7).getType()).isEqualTo(StickerType.NORMAL);
		assertThat(stored.get(7).getQuantity()).isEqualTo(1);
		verify(audit, org.mockito.Mockito.times(2)).record(eq(AuditAction.CREATE), eq("Sticker"), any(), eq("ana"), any());
	}

	@Test
	void secondBatchUpdatesAnExistingStickerAndKeepsValidItemsWhenOthersFail() {
		service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(1, null, null, null),
				new StickerBatchItem(2, null, null, null),
				new StickerBatchItem(2, null, null, null),
				new StickerBatchItem(3, null, null, null),
				new StickerBatchItem(3, null, null, null),
				new StickerBatchItem(3, null, null, null),
				new StickerBatchItem(4, null, null, null),
				new StickerBatchItem(5, null, null, null),
				new StickerBatchItem(5, null, null, null))), "ana");

		BatchResultResponse second = service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(3, null, null, null),
				new StickerBatchItem(6, null, null, null),
				new StickerBatchItem(25, null, null, null),
				new StickerBatchItem(0, null, null, null))), "ana");

		assertThat(second.created()).isEqualTo(1);
		assertThat(second.updated()).isEqualTo(1);
		assertThat(second.rejected()).isEqualTo(2);
		assertThat(stored.get(3).getQuantity()).isEqualTo(4);
		assertThat(stored.get(6).getQuantity()).isEqualTo(1);
		when(stickers.findByAlbumIdOrderByNumberAsc(1L)).thenReturn(List.copyOf(stored.values()));
		var missing = service.missing(1L);
		assertThat(missing.missingCount()).isEqualTo(14);
		assertThat(missing.missing()).extracting(item -> item.number()).containsExactly(7, 8, 9, 10, 11, 12, 13, 14, 15,
				16, 17, 18, 19, 20);
		when(stickers.findByAlbumIdAndQuantityGreaterThanOrderByNumberAsc(1L, 1))
				.thenReturn(stored.values().stream().filter(sticker -> sticker.getQuantity() > 1)
						.sorted(java.util.Comparator.comparingInt(Sticker::getNumber)).toList());
		var duplicates = service.duplicates(1L);
		assertThat(duplicates.duplicateTypes()).isEqualTo(3);
		assertThat(duplicates.totalDuplicates()).isEqualTo(5);
		assertThat(duplicates.duplicates()).extracting(item -> item.number(), item -> item.duplicates())
				.containsExactly(org.assertj.core.groups.Tuple.tuple(2, 1), org.assertj.core.groups.Tuple.tuple(3, 3),
						org.assertj.core.groups.Tuple.tuple(5, 1));
	}

	@Test
	void batchRejectsTheItemThatWouldExceed999AndKeepsTheRest() {
		BatchResultResponse result = service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(1, "Tope", StickerType.NORMAL, 600),
				new StickerBatchItem(1, null, null, 500),
				new StickerBatchItem(2, null, null, 1))), "ana");

		assertThat(result.created()).isEqualTo(2);
		assertThat(result.updated()).isZero();
		assertThat(result.rejected()).isEqualTo(1);
		assertThat(result.rejections()).singleElement().satisfies(rejection -> {
			assertThat(rejection.index()).isEqualTo(1);
			assertThat(rejection.number()).isEqualTo(1);
			assertThat(rejection.reason()).isEqualTo("La cantidad no puede superar 999");
		});
		assertThat(stored.get(1).getQuantity()).isEqualTo(600);
		assertThat(stored.get(2).getQuantity()).isEqualTo(1);
	}

	@Test
	void batchRejectsQuantitiesThatWouldOverflowTheInteger() {
		BatchResultResponse result = service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(1, null, null, 2_000_000_000),
				new StickerBatchItem(1, null, null, 2_000_000_000))), "ana");

		assertThat(result.created()).isZero();
		assertThat(result.updated()).isZero();
		assertThat(result.rejected()).isEqualTo(2);
		assertThat(result.rejections()).allSatisfy(rejection -> assertThat(rejection.reason())
				.isEqualTo("La cantidad no puede superar 999"));
		assertThat(stored).doesNotContainKey(1);
	}

	@Test
	void aFullyInvalidBatchDoesNotPersistAnything() {
		BatchResultResponse result = service.addBatch(1L, new StickerBatchRequest(List.of(
				new StickerBatchItem(null, "X", null, null),
				new StickerBatchItem(4, " ", null, null),
				new StickerBatchItem(4, "n", null, 0))), "ana");

		assertThat(result.created()).isZero();
		assertThat(result.updated()).isZero();
		assertThat(result.rejected()).isEqualTo(3);
		verify(stickers, never()).save(any());
		verify(audit, never()).record(any(), any(), any(), any(), any());
	}

	@Test
	void missingAlbumAndARegisteredZeroQuantityCountAsMissing() {
		when(albums.findById(99L)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.missing(99L)).isInstanceOf(NotFoundException.class);

		Sticker empty = new Sticker();
		empty.setId(8L);
		empty.setNumber(2);
		empty.setName("Cero");
		empty.setQuantity(0);
		when(stickers.findByAlbumIdOrderByNumberAsc(1L)).thenReturn(List.of(empty));
		var missing = service.missing(1L);
		assertThat(missing.missingCount()).isEqualTo(20);
		assertThat(missing.missing().get(1).name()).isEqualTo("Cero");
		assertThat(missing.missing().getFirst().name()).isNull();
	}

	@Test
	void duplicatesOfAnAlbumWithoutStickersAreEmpty() {
		when(stickers.findByAlbumIdAndQuantityGreaterThanOrderByNumberAsc(1L, 1)).thenReturn(List.of());

		var duplicates = service.duplicates(1L);

		assertThat(duplicates.duplicates()).isEmpty();
		assertThat(duplicates.totalDuplicates()).isZero();
		assertThat(duplicates.duplicateTypes()).isZero();
	}

	@Test
	void batchUsesTheAlbumTypeAsDefaultAndRejectsADifferentOne() {
		when(albums.findById(2L)).thenReturn(Optional.of(album(2L, AlbumStickerType.SHINY)));
		when(stickers.findByAlbumIdAndNumberIn(eq(2L), any())).thenReturn(List.of());

		BatchResultResponse result = service.addBatch(2L, new StickerBatchRequest(List.of(
				new StickerBatchItem(1, null, null, null),
				new StickerBatchItem(2, "Otra", StickerType.NORMAL, 1))), "ana");

		assertThat(result.created()).isEqualTo(1);
		assertThat(result.rejected()).isEqualTo(1);
		assertThat(result.rejections().getFirst().reason()).contains("tipo");
		assertThat(stored.get(1).getType()).isEqualTo(StickerType.SHINY);
	}

	private static Album album(AlbumStickerType type) {
		return album(1L, type);
	}

	private static Album album(Long id, AlbumStickerType type) {
		Album album = new Album();
		album.setId(id);
		album.setStickerType(type);
		album.setTotalStickers(20);
		return album;
	}
}
