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
import org.apache.commons.lang3.StringUtils;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.TagField;
import org.jaudiotagger.tag.id3.AbstractID3v2Frame;
import org.jspecify.annotations.NonNull;

import java.util.Map;

/**
 * This class try to extract any custom tag and fills any gap with standard tags (ALBUM,
 * ALBUMARTIST, ARTIST and TITLE). This is the most generic usage
 * <p>
 * This is the extractor used with the {@code --update-all} program argument.
 */
public class MetadataExtractor {

	protected final Map<JellyfinMetadata, String> metadata;

	protected MetadataExtractor(Map<JellyfinMetadata, String> metadata) {
		this.metadata = metadata;
	}

	/**
	 * Tries to extract the custom tags after their name from configuration file
	 * @param tag current tag
	 * @param scannedMetadata metadata map
	 */
	public void extractMetadata(Tag tag, Map<JellyfinMetadata, String> scannedMetadata) {
		for (TagField field : tag.getFields("TXXX")) {
			if (!field.isBinary() && field instanceof AbstractID3v2Frame id3v2Frame) {
				String description = id3v2Frame.getBody().getObjectValue("Description").toString();
				String value = id3v2Frame.getBody().getUserFriendlyValue();

				for (Map.Entry<JellyfinMetadata, String> entry : metadata.entrySet()) {
					// In the wanted metadata map we find the field in TXXX
					if (entry.getValue().equals(description)) {
						scannedMetadata.put(entry.getKey(), value);
						break;
					}
				}
			}
		}

		fillMissingData(tag, scannedMetadata);
	}

	/**
	 * Tries to fill missing data into the custom/extended tags from the standard tags
	 * @param tag current file tag
	 * @param scannedMetadata metadata map
	 */
	void fillMissingData(Tag tag, Map<JellyfinMetadata, String> scannedMetadata) {
		scannedMetadata.compute(JellyfinMetadata.ALBUM, (_, value) -> StringUtils.isBlank(value)
				? tag.getAll(FieldKey.ALBUM).stream().findFirst().orElse(null) : value);

		scannedMetadata.compute(JellyfinMetadata.ALBUMARTIST,
				(_, value) -> StringUtils.isBlank(value) ? joinValues(tag, FieldKey.ALBUM_ARTIST) : value);

		scannedMetadata.compute(JellyfinMetadata.ARTIST,
				(_, value) -> StringUtils.isBlank(value) ? joinValues(tag, FieldKey.ARTIST) : value);

		scannedMetadata.compute(JellyfinMetadata.TITLE, (_, value) -> StringUtils.isBlank(value)
				? tag.getAll(FieldKey.TITLE).stream().findFirst().orElse(null) : value);
	}

	@NonNull String joinValues(Tag tag, FieldKey key) {
		return String.join("\0", tag.getAll(key));
	}

}
