package com.laminas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.response.StickerResponse;
import com.laminas.entity.StickerType;
import com.laminas.exception.ApiExceptionHandler;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.exception.PhotoTooLargeException;
import com.laminas.exception.UnsupportedPhotoException;
import com.laminas.service.StickerService;
import com.laminas.storage.StoredPhoto;

@WebMvcTest(controllers = StickerController.class)
@Import({ApiExceptionHandler.class, ActorResolver.class})
class StickerControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private StickerService stickers;

	@Test
	void createListGetUpdateAndDelete() throws Exception {
		when(stickers.create(eq(1L), any(), eq("system"))).thenReturn(response(true));
		when(stickers.findByAlbum(1L)).thenReturn(java.util.List.of(response(false)));
		when(stickers.findById(9L)).thenReturn(response(false));
		when(stickers.update(eq(9L), any(), eq("system"))).thenReturn(response(false));

		mvc.perform(post("/api/v1/albums/1/stickers").contentType(MediaType.APPLICATION_JSON).content(body()))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.quantity").value(1));
		mvc.perform(get("/api/v1/albums/1/stickers")).andExpect(status().isOk()).andExpect(jsonPath("$[0].number").value(5));
		mvc.perform(get("/api/v1/stickers/9")).andExpect(status().isOk());
		mvc.perform(put("/api/v1/stickers/9").contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isOk());
		mvc.perform(delete("/api/v1/stickers/9")).andExpect(status().isNoContent());
	}

	@Test
	void rejectsANegativeQuantityADuplicateAndAMissingSticker() throws Exception {
		when(stickers.create(eq(1L), any(), any())).thenThrow(new ConflictException("Ya existe una lámina con el número 5 en el álbum"));
		when(stickers.findById(99L)).thenThrow(new NotFoundException("No existe la lámina 99"));

		mvc.perform(post("/api/v1/albums/1/stickers").contentType(MediaType.APPLICATION_JSON)
				.content("{\"number\":5,\"name\":\"Uno\",\"type\":\"NORMAL\",\"quantity\":-1}")).andExpect(status().isBadRequest());
		mvc.perform(post("/api/v1/albums/1/stickers").contentType(MediaType.APPLICATION_JSON)
				.content("{\"number\":5,\"name\":\"Uno\",\"type\":\"NORMAL\",\"quantity\":1000}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.containsString("no puede superar 999")));
		mvc.perform(post("/api/v1/albums/1/stickers").contentType(MediaType.APPLICATION_JSON).content(body()))
				.andExpect(status().isConflict());
		mvc.perform(get("/api/v1/stickers/99")).andExpect(status().isNotFound());
	}

	@Test
	void photoUploadDownloadAndRejections() throws Exception {
		when(stickers.uploadPhoto(eq(9L), any(), eq("system"))).thenReturn(response(true));
		when(stickers.getPhoto(9L)).thenReturn(new StoredPhoto(new byte[] {1, 2}, "image/png"));
		when(stickers.getPhoto(8L)).thenThrow(new NotFoundException("La lámina no tiene foto"));
		when(stickers.uploadPhoto(eq(7L), any(), any())).thenThrow(new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG"));
		when(stickers.uploadPhoto(eq(6L), any(), any())).thenThrow(new PhotoTooLargeException("La foto no puede superar 5 MB"));

		MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});
		mvc.perform(multipart("/api/v1/stickers/9/photo").file(file)).andExpect(status().isOk())
				.andExpect(jsonPath("$.hasPhoto").value(true));
		mvc.perform(get("/api/v1/stickers/9/photo")).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
		mvc.perform(get("/api/v1/stickers/8/photo")).andExpect(status().isNotFound());
		mvc.perform(multipart("/api/v1/stickers/7/photo").file(file)).andExpect(status().isUnsupportedMediaType());
		mvc.perform(multipart("/api/v1/stickers/6/photo").file(file)).andExpect(status().isContentTooLarge());
		mvc.perform(multipart("/api/v1/stickers/9/photo")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("La solicitud debe incluir la parte file"));
	}

	private static StickerResponse response(boolean photo) {
		Instant now = Instant.parse("2026-01-01T00:00:00Z");
		return new StickerResponse(9L, 1L, 5, "Uno", StickerType.NORMAL, 1, photo,
				photo ? "/api/v1/stickers/9/photo" : null, now, now);
	}

	private static String body() {
		return "{\"number\":5,\"name\":\"Uno\",\"type\":\"NORMAL\",\"quantity\":1}";
	}
}
