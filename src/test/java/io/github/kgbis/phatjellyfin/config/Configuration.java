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
package io.github.kgbis.phatjellyfin.config;

import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Configuration {

	public static FullConfig createDefaultConfig() {
		return FullConfig.builder()
			.defaultServer("dummy")
			.servers(Map.of("dummy",
					JellyfinServerData.builder().url("http://dummy:8096").apiKey("dummy-api-key").build()))
			.metadata(Map.of(JellyfinMetadata.ALBUM, "JF_ALBUM", JellyfinMetadata.ALBUMARTIST, "JF_ALBUMARTIST",
					JellyfinMetadata.ARTIST, "JF_ARTIST", JellyfinMetadata.TITLE, "JF_TITLE"))
			.rootFolders(Set.of())
			.recursive(false)
			.apply(false)
			.update(false)
			.libraryPaths(List.of())
			.defaults(false)
			.build();
	}

	public static LegacyConfig legacyConfig() {
		JellyfinServerData serverData = new JellyfinServerData("http://localhost:8096", UUID.randomUUID().toString());

		// @formatter:off
        Map<JellyfinMetadata, String> metadata = Map.of(
                JellyfinMetadata.TITLE,        "TITLE",
                JellyfinMetadata.ARTIST,       "ARTIST",
                JellyfinMetadata.ALBUM,        "ALBUM",
                JellyfinMetadata.ALBUMARTIST, "ALBUMARTIST");
        // @formatter:on

		return new LegacyConfig(serverData, metadata, false);
	}

}
