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
package io.github.kgbis.phatjellyfin.importer;

import lombok.Getter;

/**
 * Jellyfin
 */
@Getter
public enum Mp3Metadata {

	// Configurable tag destination
	// @formatter:off
	TITLE("Title", true),
	ALBUM("Album", true),
	ARTIST("Artist", true),
	ALBUM_ARTIST("Album Artist", true),
	// @formatter:on

	// fixed tag destination (only for --update)
	COMMENT("Comment", false),
	GENRE("Genre", false),
	TRACK("Track number", false),
	YEAR("Year", false);

	private final String displayName;

	private final boolean configurable;

	Mp3Metadata(String displayName, boolean configurable) {
		this.displayName = displayName;
		this.configurable = configurable;
	}

}
