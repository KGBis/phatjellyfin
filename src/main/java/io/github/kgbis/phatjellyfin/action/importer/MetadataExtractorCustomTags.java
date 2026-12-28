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

import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import org.jaudiotagger.tag.Tag;

import java.util.Map;

/**
 * This class uses parent TXXX tag extraction and missing tag filling except if file
 * didn't bring any which means that file doesn't have non-standard tags
 */
public class MetadataExtractorCustomTags extends MetadataExtractor {

	protected MetadataExtractorCustomTags(Map<JellyfinMetadata, String> metadata) {
		super(metadata);
	}

	@Override
	void fillMissingData(Tag tag, Map<JellyfinMetadata, String> scannedMetadata) {
		// Not a single TXXX field extracted
		if (scannedMetadata.isEmpty()) {
			return;
		}

		super.fillMissingData(tag, scannedMetadata);
	}

}
