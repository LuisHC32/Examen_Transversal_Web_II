package com.laminas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.StickerRequest;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.BusinessRuleException;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.storage.FileStorageService;

@ExtendWith(MockitoExtension.class)
class StickerServiceTest {

	@Mock
	private AlbumRepository albums;

	@Mock
	private StickerRepository stickers;

	@Mock
	private AuditService audit;

	@Mock
	private FileStorageService storage;

	@InjectMocks
	private StickerService service;

	@Test
	void createRejectsANumberOutsideTheAlbum() {
		when(albums.findById(1L)).thenReturn(Optional.of(album(AlbumStickerType.MIXED)));

		assertThatThrownBy(() -> service.create(1L, request(25, StickerType.NORMAL, 1), "ana"))
				.isInstanceOf(BusinessRuleException.class);
		verify(stickers, never()).save(any());
	}

	@Test
	void createRejectsADuplicateNumber() {
		when(albums.findById(1L)).thenReturn(Optional.of(album(AlbumStickerType.MIXED)));
		when(stickers.existsByAlbumIdAndNumber(1L, 5)).thenReturn(true);

		assertThatThrownBy(() -> service.create(1L, request(5, StickerType.NORMAL, 1), "ana"))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void createRejectsANegativeQuantity() {
		when(albums.findById(1L)).thenReturn(Optional.of(album(AlbumStickerType.MIXED)));

		assertThatThrownBy(() -> service.create(1L, request(5, StickerType.NORMAL, -1), "ana"))
				.isInstanceOf(BusinessRuleException.class);
	}

	@Test
	void createRejectsATypeThatDoesNotMatchTheAlbum() {
		when(albums.findById(1L)).thenReturn(Optional.of(album(AlbumStickerType.SHINY)));

		assertThatThrownBy(() -> service.create(1L, request(5, StickerType.NORMAL, 1), "ana"))
				.isInstanceOf(BusinessRuleException.class);
	}

	@Test
	void createRequiresAnExistingAlbum() {
		when(albums.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.create(99L, request(1, StickerType.NORMAL, 0), "ana"))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void updateKeepsTheQuantityWhenItIsOmittedAndSkipsAuditIfNothingChanges() {
		Sticker sticker = sticker();
		when(stickers.findById(9L)).thenReturn(Optional.of(sticker));
		when(stickers.existsByAlbumIdAndNumberAndIdNot(1L, 5, 9L)).thenReturn(false);

		service.update(9L, new StickerRequest(5, "Uno", StickerType.NORMAL, null), "ana");

		assertThat(sticker.getQuantity()).isZero();
		verify(audit, never()).record(any(), any(), any(), any(), any());
	}

	@Test
	void updateRejectsANumberAlreadyUsedInTheAlbum() {
		when(stickers.findById(9L)).thenReturn(Optional.of(sticker()));
		when(stickers.existsByAlbumIdAndNumberAndIdNot(1L, 6, 9L)).thenReturn(true);

		assertThatThrownBy(() -> service.update(9L, request(6, StickerType.NORMAL, 1), "ana"))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void uploadReplacesThePhotoOnlyAfterCommit() {
		Sticker sticker = sticker();
		sticker.setPhotoFileName("anterior.png");
		when(stickers.findById(9L)).thenReturn(Optional.of(sticker));
		when(storage.store(eq(9L), any())).thenReturn("sticker-9-nuevo.png");
		TransactionSynchronizationManager.initSynchronization();
		try {
			var response = service.uploadPhoto(9L, new MockMultipartFile("file", "a.png", "image/png", new byte[] {1}),
					"ana");

			assertThat(response.hasPhoto()).isTrue();
			assertThat(response.photoUrl()).isEqualTo("/api/v1/stickers/9/photo");
			verify(storage, never()).delete("anterior.png");
			for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
				synchronization.afterCommit();
			}
			verify(storage).delete("anterior.png");
			@SuppressWarnings("unchecked")
			ArgumentCaptor<List<AuditChange>> changes = ArgumentCaptor.forClass(List.class);
			verify(audit).record(eq(AuditAction.UPDATE), eq("Sticker"), eq(9L), eq("ana"), changes.capture());
			assertThat(changes.getValue()).containsExactly(new AuditChange("photoFileName", "anterior.png",
					"sticker-9-nuevo.png"));
		}
		finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void photoOfAStickerWithoutAFileIsNotFound() {
		when(stickers.findById(9L)).thenReturn(Optional.of(sticker()));

		assertThatThrownBy(() -> service.getPhoto(9L)).isInstanceOf(NotFoundException.class);
	}

	private static Album album(AlbumStickerType type) {
		Album album = new Album();
		album.setId(1L);
		album.setStickerType(type);
		album.setTotalStickers(20);
		return album;
	}

	private static Sticker sticker() {
		Sticker sticker = new Sticker();
		sticker.setId(9L);
		sticker.setNumber(5);
		sticker.setName("Uno");
		sticker.setType(StickerType.NORMAL);
		sticker.setQuantity(0);
		album(AlbumStickerType.MIXED).addSticker(sticker);
		return sticker;
	}

	private static StickerRequest request(int number, StickerType type, int quantity) {
		return new StickerRequest(number, "Uno", type, quantity);
	}
}
