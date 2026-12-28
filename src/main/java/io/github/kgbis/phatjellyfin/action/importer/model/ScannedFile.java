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

import lombok.Builder;

import java.util.Map;
import java.util.Set;

@Builder
public record ScannedFile(String path, Integer track, Integer disc, Integer year, Set<String> genres,
		Map<JellyfinMetadata, String> metadata) {

	public static ScannedFile toSkip(String path) {
		return new ScannedFile(path, null, null, null, null, null);
	}

	public static ScannedFile toKeep(String path, CommonTags commonTags, Map<JellyfinMetadata, String> metadata) {
		return new ScannedFile(path, commonTags.trackNumber(), commonTags.discNumber(), commonTags.productionYear(),
				commonTags.genres(), metadata);
	}

	public ScannedFile withPath(String path) {
		return new ScannedFile(path, track, disc, year, genres, metadata);
	}
}
