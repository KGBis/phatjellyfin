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

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.SuperBuilder;
import lombok.ToString;

import java.util.Map;

@SuperBuilder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
public class BasicConfig {

	private static final String CONFIG_VERSION = "2.0";

	protected String defaultServer;

	protected Map<String, JellyfinServerData> servers;

	protected Map<JellyfinMetadata, String> metadata;

	@JsonProperty(value = "configVersion", access = JsonProperty.Access.READ_ONLY)
	public String getConfigVersion() {
		return CONFIG_VERSION;
	}

}
