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
package io.github.kgbis.phatjellyfin.action.importer.model;

import io.github.kgbis.phatjellyfin.client.model.Artist;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@Builder
public class AlbumToUpdate implements AlbumMatchingResult {

	private final List<Artist> albumArtists;

	private final String jellyfinId;

	private final Integer productionYear;

	private final String title;

	private final List<TrackToUpdate> tracks;

	private List<ScannedFile> unmatchedTracks;

	private Set<String> genres;

	private List<String> tags;

	private Map<String, String> providerIds;

}
