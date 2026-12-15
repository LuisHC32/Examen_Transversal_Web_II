package com.laminas.dto.request;

import com.laminas.entity.StickerType;

/**
 * Elemento de una carga por lote. No lleva validación declarativa:
 * cada elemento se acepta o se rechaza con motivo dentro del servicio.
 */
public record StickerBatchItem(Integer number, String name, StickerType type, Integer quantity) {
}
