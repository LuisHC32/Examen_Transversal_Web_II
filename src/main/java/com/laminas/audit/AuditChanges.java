package com.laminas.audit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;

/** Arma las listas {@code field/before/after} de álbumes y láminas. */
public final class AuditChanges {

	private AuditChanges() {
	}

	public static List<AuditChange> createdAlbum(Album album) {
		List<AuditChange> changes = new ArrayList<>();
		add(changes, "name", null, album.getName());
		add(changes, "description", null, album.getDescription());
		add(changes, "coverImageUrl", null, album.getCoverImageUrl());
		add(changes, "releaseDate", null, iso(album.getReleaseDate()));
		add(changes, "stickerType", null, name(album.getStickerType()));
		add(changes, "totalStickers", null, album.getTotalStickers());
		return changes;
	}

	public static List<AuditChange> updatedAlbum(String name, String description, String coverImageUrl,
			LocalDate releaseDate, AlbumStickerType stickerType, int totalStickers, Album album) {
		List<AuditChange> changes = new ArrayList<>();
		diff(changes, "name", name, album.getName());
		diff(changes, "description", description, album.getDescription());
		diff(changes, "coverImageUrl", coverImageUrl, album.getCoverImageUrl());
		diff(changes, "releaseDate", iso(releaseDate), iso(album.getReleaseDate()));
		diff(changes, "stickerType", name(stickerType), name(album.getStickerType()));
		diff(changes, "totalStickers", totalStickers, album.getTotalStickers());
		return changes;
	}

	public static List<AuditChange> deletedAlbum(Album album) {
		List<AuditChange> changes = new ArrayList<>();
		add(changes, "name", album.getName(), null);
		add(changes, "description", album.getDescription(), null);
		add(changes, "coverImageUrl", album.getCoverImageUrl(), null);
		add(changes, "releaseDate", iso(album.getReleaseDate()), null);
		add(changes, "stickerType", name(album.getStickerType()), null);
		add(changes, "totalStickers", album.getTotalStickers(), null);
		return changes;
	}

	public static List<AuditChange> createdSticker(Sticker sticker) {
		List<AuditChange> changes = new ArrayList<>();
		add(changes, "albumId", null, sticker.getAlbum().getId());
		add(changes, "number", null, sticker.getNumber());
		add(changes, "name", null, sticker.getName());
		add(changes, "type", null, name(sticker.getType()));
		add(changes, "quantity", null, sticker.getQuantity());
		add(changes, "photoFileName", null, sticker.getPhotoFileName());
		return changes;
	}

	public static List<AuditChange> updatedSticker(Long albumId, int number, String name, StickerType type,
			int quantity, String photoFileName, Sticker sticker) {
		List<AuditChange> changes = new ArrayList<>();
		diff(changes, "albumId", albumId, sticker.getAlbum().getId());
		diff(changes, "number", number, sticker.getNumber());
		diff(changes, "name", name, sticker.getName());
		diff(changes, "type", name(type), name(sticker.getType()));
		diff(changes, "quantity", quantity, sticker.getQuantity());
		diff(changes, "photoFileName", photoFileName, sticker.getPhotoFileName());
		return changes;
	}

	public static List<AuditChange> deletedSticker(Sticker sticker) {
		List<AuditChange> changes = new ArrayList<>();
		add(changes, "albumId", sticker.getAlbum().getId(), null);
		add(changes, "number", sticker.getNumber(), null);
		add(changes, "name", sticker.getName(), null);
		add(changes, "type", name(sticker.getType()), null);
		add(changes, "quantity", sticker.getQuantity(), null);
		add(changes, "photoFileName", sticker.getPhotoFileName(), null);
		return changes;
	}

	private static void diff(List<AuditChange> changes, String field, Object before, Object after) {
		if (!Objects.equals(before, after)) {
			add(changes, field, before, after);
		}
	}

	private static void add(List<AuditChange> changes, String field, Object before, Object after) {
		changes.add(new AuditChange(field, before, after));
	}

	private static String iso(LocalDate date) {
		return date == null ? null : date.toString();
	}

	private static String name(Enum<?> value) {
		return value == null ? null : value.name();
	}
}
