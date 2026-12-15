package com.laminas.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.laminas.audit.ActorResolver;
import com.laminas.dto.request.AlbumRequest;
import com.laminas.dto.response.AlbumResponse;
import com.laminas.service.AlbumService;
import jakarta.validation.Valid;

/** API de álbumes. No contiene reglas de negocio ni accede a repositorios. */
@RestController
@RequestMapping("/api/v1/albums")
public class AlbumController {

	private final AlbumService albums;
	private final ActorResolver actors;

	public AlbumController(AlbumService albums, ActorResolver actors) {
		this.albums = albums;
		this.actors = actors;
	}

	/** Crea un álbum. */
	@PostMapping
	public ResponseEntity<AlbumResponse> create(@Valid @RequestBody AlbumRequest request,
			@RequestHeader(value = "X-User", required = false) String user) {
		AlbumResponse body = albums.create(request, actors.resolve(user));
		return ResponseEntity.created(URI.create("/api/v1/albums/" + body.id())).body(body);
	}

	/** Lista los álbumes. */
	@GetMapping
	public List<AlbumResponse> list() {
		return albums.findAll();
	}

	/** Consulta un álbum. */
	@GetMapping("/{id}")
	public AlbumResponse get(@PathVariable Long id) {
		return albums.findById(id);
	}

	/** Actualiza un álbum. */
	@PutMapping("/{id}")
	public AlbumResponse update(@PathVariable Long id, @Valid @RequestBody AlbumRequest request,
			@RequestHeader(value = "X-User", required = false) String user) {
		return albums.update(id, request, actors.resolve(user));
	}

	/** Elimina un álbum y sus láminas. */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id,
			@RequestHeader(value = "X-User", required = false) String user) {
		albums.delete(id, actors.resolve(user));
		return ResponseEntity.noContent().build();
	}
}
