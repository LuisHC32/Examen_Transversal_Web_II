package com.laminas.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.request.StickerRequest;
import com.laminas.dto.response.StickerResponse;
import com.laminas.service.StickerService;
import com.laminas.storage.StoredPhoto;
import jakarta.validation.Valid;

/** API de láminas y de su foto. No contiene reglas de negocio. */
@RestController
public class StickerController {

	private final StickerService stickers;
	private final ActorResolver actors;

	public StickerController(StickerService stickers, ActorResolver actors) {
		this.stickers = stickers;
		this.actors = actors;
	}

	/** Crea una lámina en un álbum. */
	@PostMapping("/api/v1/albums/{albumId}/stickers")
	public ResponseEntity<StickerResponse> create(@PathVariable Long albumId, @Valid @RequestBody StickerRequest request,
			@RequestHeader(value = "X-User", required = false) String user) {
		StickerResponse body = stickers.create(albumId, request, actors.resolve(user));
		return ResponseEntity.status(HttpStatus.CREATED).body(body);
	}

	/** Lista las láminas de un álbum. */
	@GetMapping("/api/v1/albums/{albumId}/stickers")
	public List<StickerResponse> list(@PathVariable Long albumId) {
		return stickers.findByAlbum(albumId);
	}

	/** Consulta una lámina. */
	@GetMapping("/api/v1/stickers/{id}")
	public StickerResponse get(@PathVariable Long id) {
		return stickers.findById(id);
	}

	/** Actualiza una lámina. */
	@PutMapping("/api/v1/stickers/{id}")
	public StickerResponse update(@PathVariable Long id, @Valid @RequestBody StickerRequest request,
			@RequestHeader(value = "X-User", required = false) String user) {
		return stickers.update(id, request, actors.resolve(user));
	}

	/** Elimina una lámina. */
	@DeleteMapping("/api/v1/stickers/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id,
			@RequestHeader(value = "X-User", required = false) String user) {
		stickers.delete(id, actors.resolve(user));
		return ResponseEntity.noContent().build();
	}

	/** Sube o reemplaza la foto de una lámina. La parte del archivo se llama {@code file}. */
	@PostMapping(value = "/api/v1/stickers/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public StickerResponse uploadPhoto(@PathVariable Long id, @RequestPart("file") MultipartFile file,
			@RequestHeader(value = "X-User", required = false) String user) {
		return stickers.uploadPhoto(id, file, actors.resolve(user));
	}

	/** Descarga la foto de una lámina. */
	@GetMapping("/api/v1/stickers/{id}/photo")
	public ResponseEntity<byte[]> downloadPhoto(@PathVariable Long id) {
		StoredPhoto photo = stickers.getPhoto(id);
		return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.contentType())).body(photo.content());
	}
}
