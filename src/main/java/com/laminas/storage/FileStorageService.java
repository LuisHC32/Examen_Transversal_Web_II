package com.laminas.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.laminas.exception.NotFoundException;
import com.laminas.exception.PhotoTooLargeException;
import com.laminas.exception.UnsupportedPhotoException;

/**
 * Guarda, lee y borra fotos en disco. No conoce entidades ni la base de datos.
 * El nombre guardado siempre se genera; el nombre original no se usa como ruta.
 */
@Service
public class FileStorageService {

	public static final long MAX_BYTES = 5L * 1024 * 1024;

	private final Path root;

	public FileStorageService(@Value("${app.uploads.dir}") String directory) {
		this.root = Path.of(directory).toAbsolutePath().normalize();
	}

	/**
	 * Valida extensión, tipo, firma y tamaño, y guarda la foto.
	 *
	 * @return nombre generado, relativo a la carpeta de fotos
	 */
	public String store(long stickerId, MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new UnsupportedPhotoException("La foto está vacía o no es una imagen JPG o PNG");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new PhotoTooLargeException("La foto no puede superar 5 MB");
		}
		String extension = extensionOf(file.getOriginalFilename());
		byte[] content = read(file);
		if (content.length > MAX_BYTES) {
			throw new PhotoTooLargeException("La foto no puede superar 5 MB");
		}
		if (!signatureMatches(extension, content) || !contentTypeMatches(extension, file.getContentType())) {
			throw new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG");
		}
		String storedName = "sticker-" + stickerId + "-" + UUID.randomUUID() + "." + extension;
		Path target = resolve(storedName);
		try {
			Files.createDirectories(root);
			Files.write(target, content);
		}
		catch (IOException exception) {
			throw new IllegalStateException("No se pudo guardar la foto", exception);
		}
		return storedName;
	}

	/** Lee una foto ya guardada. Falla si el archivo no está en disco. */
	public byte[] read(String storedName) {
		Path path = resolve(storedName);
		if (!Files.isRegularFile(path)) {
			throw new NotFoundException("La lámina no tiene foto");
		}
		try {
			return Files.readAllBytes(path);
		}
		catch (IOException exception) {
			throw new NotFoundException("La lámina no tiene foto");
		}
	}

	public String contentType(String storedName) {
		String extension = extensionOf(storedName);
		if ("png".equals(extension)) {
			return "image/png";
		}
		if ("jpg".equals(extension) || "jpeg".equals(extension)) {
			return "image/jpeg";
		}
		throw new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG");
	}

	/** Borra el archivo si existe. No falla si ya no está. */
	public void delete(String storedName) {
		if (storedName == null || storedName.isBlank()) {
			return;
		}
		try {
			Files.deleteIfExists(resolve(storedName));
		}
		catch (IOException exception) {
			throw new IllegalStateException("No se pudo borrar la foto", exception);
		}
	}

	private byte[] read(MultipartFile file) {
		try {
			return file.getBytes();
		}
		catch (IOException exception) {
			throw new UnsupportedPhotoException("No se pudo leer la foto");
		}
	}

	private Path resolve(String storedName) {
		Path path = root.resolve(storedName).normalize();
		if (!path.startsWith(root)) {
			throw new UnsupportedPhotoException("El nombre de la foto no es válido");
		}
		return path;
	}

	private static String extensionOf(String filename) {
		if (filename == null || filename.isBlank()) {
			throw new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG");
		}
		String name = Path.of(filename).getFileName().toString().toLowerCase(Locale.ROOT);
		int dot = name.lastIndexOf('.');
		if (dot < 0 || dot == name.length() - 1) {
			throw new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG");
		}
		String extension = name.substring(dot + 1);
		if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
			throw new UnsupportedPhotoException("La foto debe ser un archivo JPG o PNG");
		}
		return extension;
	}

	private static boolean contentTypeMatches(String extension, String contentType) {
		if (contentType == null || contentType.isBlank()) {
			return false;
		}
		String type = contentType.toLowerCase(Locale.ROOT);
		int separator = type.indexOf(';');
		if (separator >= 0) {
			type = type.substring(0, separator).trim();
		}
		if ("png".equals(extension)) {
			return "image/png".equals(type);
		}
		return "image/jpeg".equals(type);
	}

	private static boolean signatureMatches(String extension, byte[] content) {
		if ("png".equals(extension)) {
			return content.length >= 8
					&& (content[0] & 0xFF) == 0x89
					&& content[1] == 0x50
					&& content[2] == 0x4E
					&& content[3] == 0x47
					&& content[4] == 0x0D
					&& content[5] == 0x0A
					&& content[6] == 0x1A
					&& content[7] == 0x0A;
		}
		return content.length >= 3
				&& (content[0] & 0xFF) == 0xFF
				&& (content[1] & 0xFF) == 0xD8
				&& (content[2] & 0xFF) == 0xFF;
	}
}
