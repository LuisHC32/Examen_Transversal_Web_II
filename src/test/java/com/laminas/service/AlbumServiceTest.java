package com.laminas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.AlbumRequest;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.storage.FileStorageService;

@ExtendWith(MockitoExtension.class)
class AlbumServiceTest {

	@Mock
	private AlbumRepository albums;

	@Mock
	private StickerRepository stickers;

	@Mock
	private AuditService audit;

	@Mock
	private FileStorageService storage;

	@InjectMocks
	private AlbumService service;

	@Test
	void createRejectsADuplicateNameIgnoringCase() {
		when(albums.existsByNameIgnoreCase("Mundial")).thenReturn(true);

		assertThatThrownBy(() -> service.create(request(), "ana")).isInstanceOf(ConflictException.class);

		verify(albums, never()).save(any());
		verify(audit, never()).record(any(), any(), any(), any(), any());
	}

	@Test
	void createAuditsEveryBusinessFieldWithANullBefore() {
		when(albums.existsByNameIgnoreCase("Mundial")).thenReturn(false);
		when(albums.save(any(Album.class))).thenAnswer(invocation -> {
			Album album = invocation.getArgument(0);
			album.setId(4L);
			return album;
		});

		assertThat(service.create(request(), "ana").id()).isEqualTo(4L);

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<AuditChange>> changes = ArgumentCaptor.forClass(List.class);
		verify(audit).record(eq(AuditAction.CREATE), eq("Album"), eq(4L), eq("ana"), changes.capture());
		assertThat(changes.getValue()).extracting(AuditChange::field).containsExactly("name", "description",
				"coverImageUrl", "releaseDate", "stickerType", "totalStickers");
		assertThat(changes.getValue()).allMatch(change -> change.before() == null);
		assertThat(changes.getValue()).filteredOn(change -> change.field().equals("name"))
				.extracting(AuditChange::after).containsExactly("Mundial");
	}

	@Test
	void updateRejectsATotalBelowTheHighestStickerNumber() {
		when(albums.findById(4L)).thenReturn(Optional.of(savedAlbum()));
		when(stickers.findMaxNumberByAlbumId(4L)).thenReturn(12);
		AlbumRequest shrinking = request(11);

		assertThatThrownBy(() -> service.update(4L, shrinking, "ana")).isInstanceOf(ConflictException.class);
		verify(audit, never()).record(any(), any(), any(), any(), any());
	}

	@Test
	void updateRejectsATypeThatDoesNotMatchExistingStickers() {
		when(albums.findById(4L)).thenReturn(Optional.of(savedAlbum()));
		when(stickers.findMaxNumberByAlbumId(4L)).thenReturn(1);
		when(stickers.existsByAlbumIdAndTypeNot(4L, StickerType.NORMAL)).thenReturn(true);

		assertThatThrownBy(() -> service.update(4L, request(AlbumStickerType.NORMAL), "ana"))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void updateWithTheSameValuesDoesNotAudit() {
		when(albums.findById(4L)).thenReturn(Optional.of(savedAlbum()));
		when(stickers.findMaxNumberByAlbumId(4L)).thenReturn(0);

		service.update(4L, request(), "ana");

		verify(audit, never()).record(any(), any(), any(), any(), any());
	}

	@Test
	void deleteAuditsEveryStickerBeforeTheAlbumAndRemovesPhotos() {
		Album album = savedAlbum();
		Sticker sticker = new Sticker();
		sticker.setId(9L);
		sticker.setNumber(3);
		sticker.setName("Uno");
		sticker.setType(StickerType.SHINY);
		sticker.setQuantity(2);
		sticker.setPhotoFileName("sticker-9-foto.png");
		album.addSticker(sticker);
		when(albums.findById(4L)).thenReturn(Optional.of(album));

		service.delete(4L, "ana");

		verify(audit).record(eq(AuditAction.DELETE), eq("Sticker"), eq(9L), eq("ana"), any());
		verify(audit).record(eq(AuditAction.DELETE), eq("Album"), eq(4L), eq("ana"), any());
		verify(storage).delete("sticker-9-foto.png");
		verify(albums).delete(album);
	}

	@Test
	void missingAlbumIsNotFound() {
		when(albums.findById(8L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.findById(8L)).isInstanceOf(NotFoundException.class);
	}

	private static AlbumRequest request() {
		return request(20);
	}

	private static AlbumRequest request(int total) {
		return request(AlbumStickerType.MIXED, total);
	}

	private static AlbumRequest request(AlbumStickerType type) {
		return request(type, 20);
	}

	private static AlbumRequest request(AlbumStickerType type, int total) {
		return new AlbumRequest("  Mundial  ", "desc", "http://img", LocalDate.of(2024, 1, 1), type, total);
	}

	private static Album savedAlbum() {
		Album album = new Album();
		album.setId(4L);
		album.setName("Mundial");
		album.setDescription("desc");
		album.setCoverImageUrl("http://img");
		album.setReleaseDate(LocalDate.of(2024, 1, 1));
		album.setStickerType(AlbumStickerType.MIXED);
		album.setTotalStickers(20);
		return album;
	}
}
