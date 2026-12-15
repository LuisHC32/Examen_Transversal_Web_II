package com.laminas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.response.AlbumResponse;
import com.laminas.entity.AlbumStickerType;
import com.laminas.exception.ApiExceptionHandler;
import com.laminas.exception.ConflictException;
import com.laminas.exception.NotFoundException;
import com.laminas.service.AlbumService;

@WebMvcTest(controllers = AlbumController.class)
@Import({ApiExceptionHandler.class, ActorResolver.class})
class AlbumControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private AlbumService albums;

	@Test
	void createReturns201AndUsesTheActorHeader() throws Exception {
		when(albums.create(any(), eq("luis"))).thenReturn(album());

		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).header("X-User", "luis")
				.content(validBody())).andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/v1/albums/1")))
				.andExpect(jsonPath("$.name").value("Mundial"));
	}

	@Test
	void createWithoutActorUsesSystem() throws Exception {
		when(albums.create(any(), eq("system"))).thenReturn(album());

		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).content(validBody()))
				.andExpect(status().isCreated());
	}

	@Test
	void createRejectsInvalidDataAndABrokenBody() throws Exception {
		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":" ","releaseDate":"2099-01-01","stickerType":"MIXED","totalStickers":0}
				""")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Los datos enviados no son válidos"))
				.andExpect(jsonPath("$.details").isNotEmpty());
		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).content("{"))
				.andExpect(status().isBadRequest());
		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"A\",\"releaseDate\":\"2020-01-01\",\"stickerType\":\"NOPE\",\"totalStickers\":1}"))
				.andExpect(status().isBadRequest());
		verify(albums, never()).create(any(), any());
	}

	@Test
	void createRejectsATotalAbove10000() throws Exception {
		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"Mundial","releaseDate":"2020-01-01","stickerType":"MIXED","totalStickers":10001}
				""")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Los datos enviados no son válidos"))
				.andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.containsString("no puede superar 10000")));
		verify(albums, never()).create(any(), any());
	}

	@Test
	void anUnknownRouteIs404() throws Exception {
		mvc.perform(get("/api/v1/ruta-inexistente"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No existe el recurso solicitado"))
				.andExpect(jsonPath("$.path").value("/api/v1/ruta-inexistente"));
	}

	@Test
	void anUnsupportedMethodIs405() throws Exception {
		mvc.perform(patch("/api/v1/albums"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.error").value("Method Not Allowed"))
				.andExpect(jsonPath("$.message").value("El método HTTP no está permitido"));
	}

	@Test
	void anUnsupportedContentTypeIs415() throws Exception {
		mvc.perform(post("/api/v1/albums").contentType(MediaType.TEXT_PLAIN).content("hola"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415))
				.andExpect(jsonPath("$.error").value("Unsupported Media Type"))
				.andExpect(jsonPath("$.message").value("El tipo de contenido no está soportado"));
	}

	@Test
	void getMissingAlbumIs404AndDuplicateNameIs409() throws Exception {
		when(albums.findById(9L)).thenThrow(new NotFoundException("No existe el álbum 9"));
		when(albums.create(any(), any())).thenThrow(new ConflictException("Ya existe un álbum con el nombre indicado"));

		mvc.perform(get("/api/v1/albums/9")).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Not Found"));
		mvc.perform(post("/api/v1/albums").contentType(MediaType.APPLICATION_JSON).content(validBody()))
				.andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void listUpdateAndDeleteUseTheDocumentedStatuses() throws Exception {
		when(albums.findAll()).thenReturn(java.util.List.of(album()));
		when(albums.update(eq(1L), any(), eq("system"))).thenReturn(album());

		mvc.perform(get("/api/v1/albums")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
		mvc.perform(put("/api/v1/albums/1").contentType(MediaType.APPLICATION_JSON).content(validBody()))
				.andExpect(status().isOk());
		mvc.perform(delete("/api/v1/albums/1")).andExpect(status().isNoContent());
	}

	private static AlbumResponse album() {
		Instant now = Instant.parse("2026-01-01T00:00:00Z");
		return new AlbumResponse(1L, "Mundial", null, null, LocalDate.of(2020, 1, 1), AlbumStickerType.MIXED, 20, now, now);
	}

	private static String validBody() {
		return "{\"name\":\"Mundial\",\"releaseDate\":\"2020-01-01\",\"stickerType\":\"MIXED\",\"totalStickers\":20}";
	}
}
