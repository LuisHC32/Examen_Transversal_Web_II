package com.laminas.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.laminas.entity.Album;
import com.laminas.entity.AlbumStickerType;
import com.laminas.entity.Sticker;
import com.laminas.entity.StickerType;
import com.laminas.repository.AlbumRepository;
import com.laminas.repository.StickerRepository;
import com.laminas.support.RequiresMysql;

@SpringBootTest
@RequiresMysql
class PersistenceIntegrationTest {

	@Autowired
	private AlbumRepository albums;

	@Autowired
	private StickerRepository stickers;

	@Test
	void uniqueStickerNumberAndAlbumDeleteAreEnforcedByTheDatabase() {
		Album album = albums.saveAndFlush(album());
		try {
			stickers.saveAndFlush(sticker(album, 1));
			assertThatThrownBy(() -> stickers.saveAndFlush(sticker(album, 1)))
					.isInstanceOf(DataIntegrityViolationException.class);
			assertThat(stickers.findByAlbumIdOrderByNumberAsc(album.getId())).hasSize(1);

			albums.deleteById(album.getId());
			albums.flush();
			assertThat(albums.findById(album.getId())).isEmpty();
			assertThat(stickers.findByAlbumIdOrderByNumberAsc(album.getId())).isEmpty();
		}
		finally {
			if (albums.existsById(album.getId())) {
				albums.deleteById(album.getId());
			}
		}
	}

	private static Album album() {
		Album album = new Album();
		album.setName("it-" + UUID.randomUUID());
		album.setReleaseDate(LocalDate.of(2020, 1, 1));
		album.setStickerType(AlbumStickerType.MIXED);
		album.setTotalStickers(5);
		return album;
	}

	private static Sticker sticker(Album album, int number) {
		Sticker sticker = new Sticker();
		sticker.setNumber(number);
		sticker.setName("Lámina " + number);
		sticker.setType(StickerType.NORMAL);
		sticker.setQuantity(1);
		sticker.setAlbum(album);
		return sticker;
	}
}
