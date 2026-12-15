package com.laminas.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChanges;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.StickerRequest;
import com.laminas.dto.response.StickerResponse;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.BusinessRuleException;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.storage.AfterCommit;
import com.laminas.storage.FileStorageService;
import com.laminas.storage.StoredPhoto;

/** Casos de uso de láminas y de su foto opcional. */
@Service
public class StickerService {

	private final AlbumRepository albums;
	private final StickerRepository stickers;
	private final AuditService audit;
	private final FileStorageService storage;

	public StickerService(AlbumRepository albums, StickerRepository stickers, AuditService audit,
			FileStorageService storage) {
		this.albums = albums;
		this.stickers = stickers;
		this.audit = audit;
		this.storage = storage;
	}

	/** Crea una lámina dentro de un álbum existente. */
	@Transactional
	public StickerResponse create(Long albumId, StickerRequest request, String actor) {
		Album album = loadAlbum(albumId);
		int quantity = request.quantity() == null ? 0 : request.quantity();
		validate(album, request.number(), request.type(), quantity, null);
		Sticker sticker = new Sticker();
		sticker.setNumber(request.number());
		sticker.setName(request.name().trim());
		sticker.setType(request.type());
		sticker.setQuantity(quantity);
		album.addSticker(sticker);
		sticker = stickers.save(sticker);
		audit.record(AuditAction.CREATE, "Sticker", sticker.getId(), actor, AuditChanges.createdSticker(sticker));
		return StickerResponse.from(sticker);
	}

	/** Lista las láminas de un álbum ordenadas por número. */
	@Transactional(readOnly = true)
	public List<StickerResponse> findByAlbum(Long albumId) {
		loadAlbum(albumId);
		return stickers.findByAlbumIdOrderByNumberAsc(albumId).stream().map(StickerResponse::from).toList();
	}

	/** Devuelve una lámina o responde que no existe. */
	@Transactional(readOnly = true)
	public StickerResponse findById(Long id) {
		return StickerResponse.from(load(id));
	}

	/** Actualiza una lámina. Si la cantidad no viene, se conserva. */
	@Transactional
	public StickerResponse update(Long id, StickerRequest request, String actor) {
		Sticker sticker = load(id);
		Album album = sticker.getAlbum();
		int quantity = request.quantity() == null ? sticker.getQuantity() : request.quantity();
		validate(album, request.number(), request.type(), quantity, sticker.getId());
		Long albumId = album.getId();
		int number = sticker.getNumber();
		String name = sticker.getName();
		StickerType type = sticker.getType();
		int previousQuantity = sticker.getQuantity();
		String photo = sticker.getPhotoFileName();
		sticker.setNumber(request.number());
		sticker.setName(request.name().trim());
		sticker.setType(request.type());
		sticker.setQuantity(quantity);
		var changes = AuditChanges.updatedSticker(albumId, number, name, type, previousQuantity, photo, sticker);
		if (!changes.isEmpty()) {
			stickers.save(sticker);
			audit.record(AuditAction.UPDATE, "Sticker", sticker.getId(), actor, changes);
		}
		return StickerResponse.from(sticker);
	}

	/** Elimina una lámina y, al confirmar, su foto. */
	@Transactional
	public void delete(Long id, String actor) {
		Sticker sticker = load(id);
		String photo = sticker.getPhotoFileName();
		audit.record(AuditAction.DELETE, "Sticker", sticker.getId(), actor, AuditChanges.deletedSticker(sticker));
		stickers.delete(sticker);
		AfterCommit.run(() -> storage.delete(photo));
	}

	/**
	 * Sustituye la foto de una lámina. El archivo nuevo se descarta si la
	 * transacción se revierte; el anterior se borra solo después de confirmar.
	 */
	@Transactional
	public StickerResponse uploadPhoto(Long id, MultipartFile file, String actor) {
		Sticker sticker = load(id);
		String previous = sticker.getPhotoFileName();
		String stored = storage.store(sticker.getId(), file);
		AfterCommit.onRollback(() -> storage.delete(stored));
		sticker.setPhotoFileName(stored);
		var changes = AuditChanges.updatedSticker(sticker.getAlbum().getId(), sticker.getNumber(), sticker.getName(),
				sticker.getType(), sticker.getQuantity(), previous, sticker);
		stickers.save(sticker);
		audit.record(AuditAction.UPDATE, "Sticker", sticker.getId(), actor, changes);
		if (previous != null) {
			AfterCommit.run(() -> storage.delete(previous));
		}
		return StickerResponse.from(sticker);
	}

	/** Devuelve los bytes de la foto o indica que no existe. */
	@Transactional(readOnly = true)
	public StoredPhoto getPhoto(Long id) {
		Sticker sticker = load(id);
		if (sticker.getPhotoFileName() == null) {
			throw new NotFoundException("La lámina no tiene foto");
		}
		byte[] content = storage.read(sticker.getPhotoFileName());
		return new StoredPhoto(content, storage.contentType(sticker.getPhotoFileName()));
	}

	private void validate(Album album, int number, StickerType type, int quantity, Long stickerId) {
		if (quantity < 0) {
			throw new BusinessRuleException("La cantidad no puede ser negativa");
		}
		if (number < 1 || number > album.getTotalStickers()) {
			throw new BusinessRuleException(
					"El número " + number + " está fuera del rango 1.." + album.getTotalStickers() + " del álbum");
		}
		boolean duplicate = stickerId == null
				? stickers.existsByAlbumIdAndNumber(album.getId(), number)
				: stickers.existsByAlbumIdAndNumberAndIdNot(album.getId(), number, stickerId);
		if (duplicate) {
			throw new ConflictException("Ya existe una lámina con el número " + number + " en el álbum");
		}
		if (album.getStickerType() != AlbumStickerType.MIXED && !album.getStickerType().name().equals(type.name())) {
			throw new BusinessRuleException("El tipo de la lámina no coincide con el tipo del álbum");
		}
	}

	private Album loadAlbum(Long albumId) {
		return albums.findById(albumId).orElseThrow(() -> new NotFoundException("No existe el álbum " + albumId));
	}

	private Sticker load(Long id) {
		return stickers.findById(id).orElseThrow(() -> new NotFoundException("No existe la lámina " + id));
	}
}
