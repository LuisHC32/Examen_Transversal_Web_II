package com.laminas.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.request.StickerBatchRequest;
import com.laminas.dto.response.BatchResultResponse;
import com.laminas.dto.response.DuplicateStickersResponse;
import com.laminas.dto.response.MissingStickersResponse;
import com.laminas.service.StickerCollectionService;
import jakarta.validation.Valid;

/**
 * Carga por lote, faltantes y repetidas.
 * No calcula: delega en {@link StickerCollectionService}.
 */
@RestController
@RequestMapping("/api/v1/albums/{albumId}/stickers")
public class StickerCollectionController {

	private final StickerCollectionService collections;
	private final ActorResolver actors;

	public StickerCollectionController(StickerCollectionService collections, ActorResolver actors) {
		this.collections = collections;
		this.actors = actors;
	}

	/** Carga varias láminas en una sola solicitud. */
	@PostMapping("/batch")
	public BatchResultResponse batch(@PathVariable Long albumId, @Valid @RequestBody StickerBatchRequest request,
			@RequestHeader(value = "X-User", required = false) String user) {
		return collections.addBatch(albumId, request, actors.resolve(user));
	}

	/** Lista las láminas faltantes del álbum. */
	@GetMapping("/missing")
	public MissingStickersResponse missing(@PathVariable Long albumId) {
		return collections.missing(albumId);
	}

	/** Lista las láminas repetidas del álbum y cuántas copias sobran. */
	@GetMapping("/duplicates")
	public DuplicateStickersResponse duplicates(@PathVariable Long albumId) {
		return collections.duplicates(albumId);
	}
}
