package com.laminas.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChanges;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.AlbumRequest;
import com.laminas.dto.response.AlbumResponse;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.storage.AfterCommit;
import com.laminas.storage.FileStorageService;

/** Casos de uso de álbumes: alta, consulta, actualización y eliminación en cascada. */
@Service
public class AlbumService {

	private final AlbumRepository albums;
	private final StickerRepository stickers;
	private final AuditService audit;
	private final FileStorageService storage;

	public AlbumService(AlbumRepository albums, StickerRepository stickers, AuditService audit,
			FileStorageService storage) {
		this.albums = albums;
		this.stickers = stickers;
		this.audit = audit;
		this.storage = storage;
	}

	/** Crea un álbum y registra la auditoría de creación. */
	@Transactional
	public AlbumResponse create(AlbumRequest request, String actor) {
		String name = request.name().trim();
		if (albums.existsByNameIgnoreCase(name)) {
			throw new ConflictException("Ya existe un álbum con el nombre indicado");
		}
		Album album = new Album();
		apply(album, request);
		album = albums.save(album);
		audit.record(AuditAction.CREATE, "Album", album.getId(), actor, AuditChanges.createdAlbum(album));
		return AlbumResponse.from(album);
	}

	/** Lista los álbumes ordenados por identificador. */
	@Transactional(readOnly = true)
	public List<AlbumResponse> findAll() {
		return albums.findAll(Sort.by("id")).stream().map(AlbumResponse::from).toList();
	}

	/** Devuelve un álbum o responde que no existe. */
	@Transactional(readOnly = true)
	public AlbumResponse findById(Long id) {
		return AlbumResponse.from(load(id));
	}

	/**
	 * Reemplaza los datos del álbum. No permite bajar el total bajo el mayor
	 * número ya usado ni dejar un tipo incompatible con las láminas existentes.
	 */
	@Transactional
	public AlbumResponse update(Long id, AlbumRequest request, String actor) {
		Album album = load(id);
		String name = request.name().trim();
		if (albums.existsByNameIgnoreCaseAndIdNot(name, id)) {
			throw new ConflictException("Ya existe un álbum con el nombre indicado");
		}
		int maxNumber = stickers.findMaxNumberByAlbumId(id);
		if (request.totalStickers() < maxNumber) {
			throw new ConflictException(
					"No se puede reducir el total de láminas por debajo del número " + maxNumber + " ya registrado");
		}
		if (request.stickerType() != album.getStickerType() && request.stickerType() != AlbumStickerType.MIXED
				&& stickers.existsByAlbumIdAndTypeNot(id, StickerType.valueOf(request.stickerType().name()))) {
			throw new ConflictException("No se puede cambiar el tipo del álbum porque tiene láminas de otro tipo");
		}
		String previousName = album.getName();
		String previousDescription = album.getDescription();
		String previousCover = album.getCoverImageUrl();
		LocalDate previousRelease = album.getReleaseDate();
		AlbumStickerType previousType = album.getStickerType();
		int previousTotal = album.getTotalStickers();
		apply(album, request);
		var changes = AuditChanges.updatedAlbum(previousName, previousDescription, previousCover, previousRelease,
				previousType, previousTotal, album);
		if (!changes.isEmpty()) {
			albums.save(album);
			audit.record(AuditAction.UPDATE, "Album", album.getId(), actor, changes);
		}
		return AlbumResponse.from(album);
	}

	/**
	 * Elimina el álbum y sus láminas. Audita cada lámina y después el álbum.
	 * Las fotos se borran del disco solo si la transacción confirma.
	 */
	@Transactional
	public void delete(Long id, String actor) {
		Album album = load(id);
		for (Sticker sticker : List.copyOf(album.getStickers())) {
			audit.record(AuditAction.DELETE, "Sticker", sticker.getId(), actor, AuditChanges.deletedSticker(sticker));
			String photo = sticker.getPhotoFileName();
			AfterCommit.run(() -> storage.delete(photo));
		}
		audit.record(AuditAction.DELETE, "Album", album.getId(), actor, AuditChanges.deletedAlbum(album));
		albums.delete(album);
	}

	private Album load(Long id) {
		return albums.findById(id).orElseThrow(() -> new NotFoundException("No existe el álbum " + id));
	}

	private static void apply(Album album, AlbumRequest request) {
		album.setName(request.name().trim());
		album.setDescription(blankToNull(request.description()));
		album.setCoverImageUrl(blankToNull(request.coverImageUrl()));
		album.setReleaseDate(request.releaseDate());
		album.setStickerType(request.stickerType());
		album.setTotalStickers(request.totalStickers());
	}

	private static String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
