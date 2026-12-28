/*
 * PhatJellyfin
 * Copyright (C) 2026 Enrique García (https://github.com/KGBis)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package io.github.kgbis.phatjellyfin.action.importer;

import io.github.kgbis.phatjellyfin.action.AbstractCommandExecutor;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.Artist;
import io.github.kgbis.phatjellyfin.client.model.Item;
import io.github.kgbis.phatjellyfin.client.model.UpdateItem;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static io.github.kgbis.phatjellyfin.client.JellyfinClient.ITEMS_ARTIST_ALBUM_QUERYPARAMS;

@Slf4j
@Singleton
public class ArtistHelper {

	private static final String CUSTOM_SEPARATOR = "\0";

	private final Map<String, Artist> artists;

	private final JellyfinClient jellyfinClient;

	@Inject
	public ArtistHelper(JellyfinClient jellyfinClient) {
		this.jellyfinClient = jellyfinClient;
		this.artists = new HashMap<>();
	}

	/**
	 * Adds an {@linkplain Artist} to this class' map
	 * @param artist the artist to store
	 */
	public void addArtist(Artist artist) {
		if (artist != null) {
			artists.putIfAbsent(Matcher.normalize(artist.getName()), artist);
		}
	}

	public List<Artist> toArtists(String value) {
		if (value == null) {
			return List.of();
		}

		return Arrays.stream(StringUtils.split(value, CUSTOM_SEPARATOR))
			.map(String::trim)
			.map(this::getOrCreateArtist)
			.toList();
	}

	/**
	 * Tries to return the Album Artist from the parameter
	 * @param artist Album Artist
	 * @return Optional {@linkplain Item}
	 * @throws IOException from HTTP Client
	 * @throws InterruptedException from HTTP Client
	 */
	public Optional<Item> findArtist(String artist) throws IOException, InterruptedException {
		Map<String, String> queryParams = new HashMap<>(ITEMS_ARTIST_ALBUM_QUERYPARAMS);
		queryParams.put("searchTerm", artist);

		return jellyfinClient.getItems(queryParams)
			.items()
			.stream()
			.filter(item -> "MusicArtist".equals(item.type()))
			.filter(item -> Matcher.normalize(artist).equals(Matcher.normalize(item.name())))
			.findFirst();
	}

	@SuppressWarnings("java:S2142")
	private Artist getOrCreateArtist(String name) {
		String key = Matcher.normalize(name);
		return artists.computeIfAbsent(key, k -> {
			Artist.ArtistBuilder builder = Artist.builder().name(name);
			try {
				log.debug("Accessing Jellyfin to get missing artist '{}'", name);
				Optional<Item> optionalItem = findArtist(k);
				if (optionalItem.isPresent()) {
					Item item = optionalItem.get();
					log.debug("Got Jellyfin missing artist id: {}", item.id());
					updateIfNotMatch(name, item);
					return builder.id(item.id()).build();
				}
				else {
					log.debug("Got nothing in Jellyfin...");
					return builder.build();
				}
			}
			catch (IOException | InterruptedException e) {
				AbstractCommandExecutor.handleInterruptedException(e);
				return builder.build();
			}
		});
	}

	// SonarQube doesn't like re-interrupt "InterruptedException" in a foreign static method
	@SuppressWarnings("java:S2142")
	private void updateIfNotMatch(String tagName, Item jellyfinItem) {
		String jellyName = jellyfinItem.name();
		String id = jellyfinItem.id();

		if (!tagName.equals(jellyName)) {
			log.info("Artist name from tag '{}' does not match Jellyfin name '{}'... updating", tagName, jellyName);

			UpdateItem updateItem = UpdateItem.builder()
				.jellyfinId(id)
				.title(tagName)
				.lockedFields(Set.of("Name"))
				.build();
			try {
				jellyfinClient.updateItem(id, updateItem);
			}
			catch (IOException | InterruptedException e) {
				AbstractCommandExecutor.handleInterruptedException(e);
				log.error("Error while updating artist '{}'", tagName);
			}
		}
	}

}
