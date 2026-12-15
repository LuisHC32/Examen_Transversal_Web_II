package com.laminas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.response.BatchResultResponse;
import com.laminas.dto.response.DuplicateStickersResponse;
import com.laminas.dto.response.MissingStickerResponse;
import com.laminas.dto.response.MissingStickersResponse;
import com.laminas.exception.ApiExceptionHandler;
import com.laminas.exception.NotFoundException;
import com.laminas.service.StickerCollectionService;

@WebMvcTest(controllers = StickerCollectionController.class)
@Import({ApiExceptionHandler.class, ActorResolver.class})
class StickerCollectionControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private StickerCollectionService collections;

	@Test
	void batchMissingAndDuplicates() throws Exception {
		when(collections.addBatch(eq(1L), any(), eq("system")))
				.thenReturn(new BatchResultResponse(1L, 2, 1, 1, 0, List.of()));
		when(collections.missing(1L)).thenReturn(new MissingStickersResponse(1L, 20, 1, List.of(new MissingStickerResponse(4, null))));
		when(collections.duplicates(1L)).thenReturn(new DuplicateStickersResponse(1L, 0, 0, List.of()));

		mvc.perform(post("/api/v1/albums/1/stickers/batch").contentType(MediaType.APPLICATION_JSON)
				.content("{\"stickers\":[{\"number\":1},{\"number\":1}]}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.created").value(1)).andExpect(jsonPath("$.updated").value(1));
		mvc.perform(get("/api/v1/albums/1/stickers/missing")).andExpect(status().isOk())
				.andExpect(jsonPath("$.missingCount").value(1));
		mvc.perform(get("/api/v1/albums/1/stickers/duplicates")).andExpect(status().isOk())
				.andExpect(jsonPath("$.duplicates").isEmpty());
	}

	@Test
	void emptyBatchIs400AndAMissingAlbumIs404() throws Exception {
		when(collections.missing(99L)).thenThrow(new NotFoundException("No existe el álbum 99"));

		mvc.perform(post("/api/v1/albums/1/stickers/batch").contentType(MediaType.APPLICATION_JSON)
				.content("{\"stickers\":[]}")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/albums/99/stickers/missing")).andExpect(status().isNotFound());
	}
}
