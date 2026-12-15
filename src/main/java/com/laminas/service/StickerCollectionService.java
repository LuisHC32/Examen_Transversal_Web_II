package com.laminas.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.laminas.audit.AuditAction;
import com.laminas.audit.AuditChange;
import com.laminas.audit.AuditChanges;
import com.laminas.audit.AuditService;
import com.laminas.dto.request.StickerBatchItem;
import com.laminas.dto.request.StickerBatchRequest;
import com.laminas.dto.response.BatchRejectionResponse;
import com.laminas.dto.response.BatchResultResponse;
import com.laminas.dto.response.DuplicateStickerResponse;
import com.laminas.dto.response.DuplicateStickersResponse;
import com.laminas.dto.response.MissingStickerResponse;
import com.laminas.dto.response.MissingStickersResponse;
import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.exception.BusinessRuleException;
import com.laminas.exception.NotFoundException;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;

/**
 * Carga por lote, láminas faltantes y láminas repetidas.
 * El cálculo vive aquí; el controlador solo entrega la respuesta.
 */
@Service
public class StickerCollectionService {

	/** Máximo de copias de una misma lámina, también tras sumar un lote. */
	static final int MAX_QUANTITY = 999;

	private final AlbumRepository albums;
	private final StickerRepository stickers;
	private final AuditService audit;

	public StickerCollectionService(AlbumRepository albums, StickerRepository stickers, AuditService audit) {
		this.albums = albums;
		this.stickers = stickers;
		this.audit = audit;
	}

	/**
	 * Aplica los elementos válidos en una sola transacción. Los inválidos se
	 * rechazan con motivo y no impiden aplicar el resto. Una lámina creada en
	 * el mismo lote cuenta solo como creada, aunque el lote la toque de nuevo.
	 */
	@Transactional
	public BatchResultResponse addBatch(Long albumId, StickerBatchRequest request, String actor) {
		Album album = load(albumId);
		List<StickerBatchItem> items = request.stickers();
		List<Integer> numbers = items.stream().map(StickerBatchItem::number).filter(Objects::nonNull).distinct().toList();
		Map<Integer, Sticker> byNumber = new HashMap<>();
		if (!numbers.isEmpty()) {
			for (Sticker sticker : stickers.findByAlbumIdAndNumberIn(albumId, numbers)) {
				byNumber.put(sticker.getNumber(), sticker);
			}
		}
		Set<Integer> preexisting = new HashSet<>(byNumber.keySet());
		Map<Integer, Integer> quantityBefore = new HashMap<>();
		Set<Integer> created = new LinkedHashSet<>();
		Set<Integer> updated = new LinkedHashSet<>();
		List<BatchRejectionResponse> rejections = new ArrayList<>();

		for (int index = 0; index < items.size(); index++) {
			StickerBatchItem item = items.get(index);
			String reason = invalidReason(album, item);
			if (reason != null) {
				rejections.add(new BatchRejectionResponse(index, item.number(), reason));
				continue;
			}
			int added = item.quantity() == null ? 1 : item.quantity();
			Sticker sticker = byNumber.get(item.number());
			int next;
			try {
				next = increasedQuantity(sticker == null ? 0 : sticker.getQuantity(), added);
			}
			catch (BusinessRuleException ex) {
				rejections.add(new BatchRejectionResponse(index, item.number(), ex.getMessage()));
				continue;
			}
			if (sticker == null) {
				sticker = new Sticker();
				sticker.setNumber(item.number());
				sticker.setName(defaultName(item));
				sticker.setType(defaultType(album, item));
				sticker.setQuantity(next);
				album.addSticker(sticker);
				byNumber.put(item.number(), sticker);
				created.add(item.number());
			}
			else {
				if (preexisting.contains(item.number()) && !quantityBefore.containsKey(item.number())) {
					quantityBefore.put(item.number(), sticker.getQuantity());
				}
				sticker.setQuantity(next);
				if (preexisting.contains(item.number())) {
					updated.add(item.number());
				}
			}
		}

		for (Integer number : created) {
			Sticker sticker = stickers.save(byNumber.get(number));
			audit.record(AuditAction.CREATE, "Sticker", sticker.getId(), actor, AuditChanges.createdSticker(sticker));
		}
		for (Integer number : updated) {
			Sticker sticker = stickers.save(byNumber.get(number));
			int before = quantityBefore.get(number);
			if (before == sticker.getQuantity()) {
				continue;
			}
			audit.record(AuditAction.UPDATE, "Sticker", sticker.getId(), actor,
					List.of(new AuditChange("quantity", before, sticker.getQuantity())));
		}
		return new BatchResultResponse(album.getId(), items.size(), created.size(), updated.size(), rejections.size(),
				rejections);
	}

	/**
	 * Números de 1 al total sin lámina, o con una lámina de cantidad 0.
	 * La cantidad 0 conserva el nombre registrado.
	 */
	@Transactional(readOnly = true)
	public MissingStickersResponse missing(Long albumId) {
		Album album = load(albumId);
		Map<Integer, Sticker> byNumber = new HashMap<>();
		for (Sticker sticker : stickers.findByAlbumIdOrderByNumberAsc(albumId)) {
			byNumber.put(sticker.getNumber(), sticker);
		}
		List<MissingStickerResponse> missing = new ArrayList<>();
		for (int number = 1; number <= album.getTotalStickers(); number++) {
			Sticker sticker = byNumber.get(number);
			if (sticker == null) {
				missing.add(new MissingStickerResponse(number, null));
			}
			else if (sticker.getQuantity() < 1) {
				missing.add(new MissingStickerResponse(number, sticker.getName()));
			}
		}
		return new MissingStickersResponse(album.getId(), album.getTotalStickers(), missing.size(), missing);
	}

	/** Láminas con cantidad mayor que 1. Las repetidas de cada una son {@code quantity - 1}. */
	@Transactional(readOnly = true)
	public DuplicateStickersResponse duplicates(Long albumId) {
		Album album = load(albumId);
		List<DuplicateStickerResponse> duplicates = new ArrayList<>();
		int total = 0;
		for (Sticker sticker : stickers.findByAlbumIdAndQuantityGreaterThanOrderByNumberAsc(albumId, 1)) {
			int extra = sticker.getQuantity() - 1;
			total += extra;
			duplicates.add(new DuplicateStickerResponse(sticker.getId(), sticker.getNumber(), sticker.getName(),
					sticker.getQuantity(), extra));
		}
		return new DuplicateStickersResponse(album.getId(), duplicates.size(), total, duplicates);
	}

	private Album load(Long albumId) {
		return albums.findById(albumId).orElseThrow(() -> new NotFoundException("No existe el álbum " + albumId));
	}

	/**
	 * Suma sin envolver el entero a negativo y rechaza un total mayor que 999.
	 * La excepción la captura el lote para devolver ese elemento como rechazado.
	 */
	private static int increasedQuantity(int current, int added) {
		int sum;
		try {
			sum = Math.addExact(current, added);
		}
		catch (ArithmeticException ex) {
			throw new BusinessRuleException("La cantidad no puede superar 999");
		}
		if (sum > MAX_QUANTITY) {
			throw new BusinessRuleException("La cantidad no puede superar 999");
		}
		return sum;
	}

	private static String invalidReason(Album album, StickerBatchItem item) {
		if (item.number() == null) {
			return "El número es obligatorio";
		}
		if (item.number() < 1 || item.number() > album.getTotalStickers()) {
			return "El número " + item.number() + " está fuera del rango 1.." + album.getTotalStickers() + " del álbum";
		}
		if (item.quantity() != null && item.quantity() < 1) {
			return "La cantidad debe ser mayor que 0";
		}
		if (item.name() != null && item.name().isBlank()) {
			return "El nombre no puede estar vacío";
		}
		if (item.name() != null && item.name().trim().length() > 150) {
			return "El nombre no puede superar 150 caracteres";
		}
		if (item.type() != null && album.getStickerType() != AlbumStickerType.MIXED
				&& !album.getStickerType().name().equals(item.type().name())) {
			return "El tipo de la lámina no coincide con el tipo del álbum";
		}
		return null;
	}

	private static String defaultName(StickerBatchItem item) {
		if (item.name() == null || item.name().isBlank()) {
			return "Lámina " + item.number();
		}
		return item.name().trim();
	}

	private static StickerType defaultType(Album album, StickerBatchItem item) {
		if (item.type() != null) {
			return item.type();
		}
		if (album.getStickerType() == AlbumStickerType.MIXED) {
			return StickerType.NORMAL;
		}
		return StickerType.valueOf(album.getStickerType().name());
	}
}
