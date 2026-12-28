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

import io.github.kgbis.phatjellyfin.client.model.Item;
import io.github.kgbis.phatjellyfin.action.importer.model.ScannedFile;

import java.text.Normalizer;
import java.util.Locale;

public interface Matcher {

	static String normalize(String value) {
		return value == null ? null
				: Normalizer.normalize(value, Normalizer.Form.NFD)
					.replaceAll("\\p{M}", "")
					.replace("¿", "")
					.replace("¡", "")
					.replaceAll("\\s+", " ")
					.trim();
	}

	static String normalizeToLowercase(String value) {
		return value == null ? null : Matcher.normalize(value).toLowerCase(Locale.ROOT);
	}

	boolean fallbackMatch(Item item, ScannedFile scannedFile);

}
