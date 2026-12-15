package com.laminas.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.laminas.exception.PhotoTooLargeException;
import com.laminas.exception.UnsupportedPhotoException;

class FileStorageServiceTest {

	private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
	private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};

	@TempDir
	private Path directory;

	@Test
	void storesAPngUnderAGeneratedNameAndReadsItBack() throws Exception {
		FileStorageService storage = new FileStorageService(directory.toString());
		MockMultipartFile file = new MockMultipartFile("file", "../../foto.png", "image/png", PNG);

		String stored = storage.store(9L, file);

		assertThat(stored).startsWith("sticker-9-").endsWith(".png");
		assertThat(stored).doesNotContain("..").doesNotContain("foto");
		assertThat(storage.read(stored)).containsExactly(PNG);
		assertThat(storage.contentType(stored)).isEqualTo("image/png");
		assertThat(Files.isRegularFile(directory.resolve(stored))).isTrue();
	}

	@Test
	void acceptsJpegAndRejectsAMismatchedSignatureExtensionOrType() {
		FileStorageService storage = new FileStorageService(directory.toString());
		assertThat(storage.store(1L, new MockMultipartFile("file", "a.jpg", "image/jpeg", JPEG))).endsWith(".jpg");
		assertThat(storage.store(1L, new MockMultipartFile("file", "a.jpeg", "image/jpeg", JPEG))).endsWith(".jpeg");

		assertThatThrownBy(() -> storage.store(1L, new MockMultipartFile("file", "a.png", "image/png", JPEG)))
				.isInstanceOf(UnsupportedPhotoException.class);
		assertThatThrownBy(() -> storage.store(1L, new MockMultipartFile("file", "a.txt", "text/plain", PNG)))
				.isInstanceOf(UnsupportedPhotoException.class);
		assertThatThrownBy(() -> storage.store(1L, new MockMultipartFile("file", "a.png", "image/jpeg", PNG)))
				.isInstanceOf(UnsupportedPhotoException.class);
		assertThatThrownBy(() -> storage.store(1L, new MockMultipartFile("file", "a.png", "image/png", new byte[0])))
				.isInstanceOf(UnsupportedPhotoException.class);
	}

	@Test
	void rejectsAFileLargerThanFiveMegabytes() {
		FileStorageService storage = new FileStorageService(directory.toString());
		MultipartFile huge = new MockMultipartFile("file", "a.png", "image/png", PNG) {
			@Override
			public long getSize() {
				return FileStorageService.MAX_BYTES + 1;
			}
		};

		assertThatThrownBy(() -> storage.store(1L, huge)).isInstanceOf(PhotoTooLargeException.class);
	}

	@Test
	void deleteRemovesTheFileAndIgnoresAMissingOne() {
		FileStorageService storage = new FileStorageService(directory.toString());
		String stored = storage.store(1L, new MockMultipartFile("file", "a.png", "image/png", PNG));

		storage.delete(stored);
		storage.delete(stored);
		storage.delete(null);

		assertThat(Files.exists(directory.resolve(stored))).isFalse();
		assertThatThrownBy(() -> storage.read(stored)).isInstanceOf(com.laminas.exception.NotFoundException.class);
	}
}
