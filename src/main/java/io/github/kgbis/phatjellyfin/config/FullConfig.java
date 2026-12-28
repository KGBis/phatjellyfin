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

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.SuperBuilder;
import lombok.ToString;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SuperBuilder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString(callSuper = true)
public class FullConfig extends BasicConfig {

	@JsonIgnore
	private Set<Path> rootFolders;

	@JsonIgnore
	private boolean recursive;

	@JsonIgnore
	private boolean apply;

	@JsonIgnore
	private boolean update;

	@JsonIgnore
	private List<String> libraryPaths;

	@JsonIgnore
	private boolean defaults;

	@JsonIgnore
	private String currentServer;

	@SuppressWarnings("java:S3252")
	public static FullConfig from(LegacyConfig legacy, String profileName) {
		return FullConfig.builder()
			.defaultServer(profileName)
			.servers(Map.of(profileName, legacy.getServerData()))
			.metadata(legacy.getMetadata())
			.build();
	}

	@SuppressWarnings("java:S3252")
	public static FullConfig createNewDefault(JellyfinServerData serverData, Map<JellyfinMetadata, String> metadata) {
		return FullConfig.builder()
			.defaultServer("default")
			.servers(Map.of("default", serverData))
			.metadata(metadata)
			.defaults(true)
			.build();
	}

	/**
	 * Returns either the current server or the default if no `--server` was provided
	 * @return {@linkplain JellyfinServerData}
	 */
	@JsonIgnore
	public JellyfinServerData getServerData() {
		return servers.get(getServerProfile());
	}

	/**
	 * Returns the server profile name. If no server was provided, it will return the default one.
	 * @return The server name
	 */
	@JsonIgnore
	public String getServerProfile() {
		return StringUtils.isBlank(currentServer) ? defaultServer :  currentServer;
	}

}
