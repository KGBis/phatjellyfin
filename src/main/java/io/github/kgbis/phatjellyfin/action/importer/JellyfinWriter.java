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

import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.UpdateItem;
import io.github.kgbis.phatjellyfin.action.importer.model.AlbumToUpdate;
import io.github.kgbis.phatjellyfin.action.importer.model.MusicKey;
import io.github.kgbis.phatjellyfin.action.importer.model.OperationResult;
import io.github.kgbis.phatjellyfin.output.Console;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.github.kgbis.phatjellyfin.output.MessageManager.UPDATING_TRACKS;

@Singleton
@Slf4j
public class JellyfinWriter {

	private final Console console;

	private final JellyfinClient jellyfinClient;

	@Inject
	public JellyfinWriter(JellyfinClient jellyfinClient, Console console) {
		this.jellyfinClient = jellyfinClient;
		this.console = console;
	}

	public Map<OperationResult<Void>, List<UpdateItem>> write(Map<MusicKey, AlbumToUpdate> toUpdateMap)
			throws IOException, InterruptedException {
		// Gather all tracks and albums to update as a single list of ID+DATA
		List<UpdateItem> itemsToUpdate = buildDataToUpdate(toUpdateMap);

		// Log items
		logItemsToUpdate(itemsToUpdate);

		// Update all
		console.println(UPDATING_TRACKS);
		Map<OperationResult<Void>, List<UpdateItem>> result = new HashMap<>();

		int size = itemsToUpdate.size();
		for (int i = 0; i < itemsToUpdate.size(); i++) {
			UpdateItem updateItem = itemsToUpdate.get(i);
			OperationResult<Void> operationResult = jellyfinClient.updateItem(updateItem.getJellyfinId(), updateItem);
			addResultToMap(result, operationResult, updateItem);
			console.progress(i + 1, size);
		}
		console.clearCurrentLine();

		return result;
	}

	private void logItemsToUpdate(List<UpdateItem> itemsToUpdate) {
		if (log.isEnabledForLevel(Level.INFO)) {
			itemsToUpdate.forEach(item -> {
				if (item.getTrackNumber() != null)
					log.info("Track to update: {}, disc {}, track {} - {}", item.getAlbum(),
							item.getDisc() == null ? "-" : item.getDisc(), item.getTrackNumber(), item.getTitle());
				else
					log.info("Album to update: {}", item.getTitle());
			});
		}
	}

	private void addResultToMap(Map<OperationResult<Void>, List<UpdateItem>> result,
			OperationResult<Void> operationResult, UpdateItem updateItem) {
		if (result.containsKey(operationResult)) {
			result.get(operationResult).add(updateItem);
		}
		else {
			result.put(operationResult, new ArrayList<>(List.of(updateItem)));
		}
	}

	private List<UpdateItem> buildDataToUpdate(Map<MusicKey, AlbumToUpdate> matchedItemsV2) {
		return matchedItemsV2.values().stream().flatMap(album -> {
			UpdateItem albumToUpdate = UpdateItem.builder()
				.jellyfinId(album.getJellyfinId())
				.title(album.getTitle())
				.albumArtists(album.getAlbumArtists())
				.artistItems(album.getAlbumArtists())
				.productionYear(album.getProductionYear())
				.genres(album.getGenres())
				.tags(album.getTags())
				.providerIds(album.getProviderIds())
				.build();
			return Stream.concat(Stream.of(albumToUpdate),
					album.getTracks()
						.stream()
						.map(track -> UpdateItem.builder()
							.jellyfinId(track.getJellyfinId())
							.title(track.getTitle())
							.album(track.getAlbum())
							.disc(track.getDisc())
							.trackNumber(track.getNumber())
							.albumArtists(track.getAlbumArtists())
							.artistItems(track.getTrackArtists())
							.productionYear(track.getYear())
							.genres(track.getGenres())
							.tags(track.getTags())
							.build()));

		}).toList();
	}

}
