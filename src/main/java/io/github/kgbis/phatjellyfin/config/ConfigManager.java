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

import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import io.github.kgbis.phatjellyfin.client.model.Folder;
import io.github.kgbis.phatjellyfin.client.model.Library;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.Application.LOG_DIR;
import static io.github.kgbis.phatjellyfin.config.ConfigException.CONFIGURATION_INCOMPLETE;
import static io.github.kgbis.phatjellyfin.config.ConfigException.CONFIGURATION_INCOMPLETE_VAL;

@Singleton
@Slf4j
public class ConfigManager {

	public static final String BAK = ".v1";

	private final ConfigStorage configStorage;

	@Getter
	private LegacyConfig legacyConfig;

	private FullConfig currentConfig;

	private CliArguments cliArguments;

	private ServerProfileManager serverProfileManager;

	@Inject
	public ConfigManager(ConfigStorage configStorage) {
		this.configStorage = configStorage;
	}

	public Path getConfigFile() {
		log.debug("LegacyConfig file path: {}", configStorage.getConfigFile());
		return configStorage.getConfigFile();
	}

	public Path getLogFile() {
		return configStorage.getConfigFile().getParent().resolve(LOG_DIR);
	}

	/**
	 * Stores command line arguments
	 * @param cliArguments command line arguments
	 */
	public void storeArguments(CliArguments cliArguments) {
		this.cliArguments = cliArguments;
	}

	/**
	 * Wheter loaded configuration is legacy or not
	 * @return true if legacy, false otherwise
	 */
	public boolean isLegacyConfig() {
		return legacyConfig != null;
	}

	/**
	 * Checks if old simple configuration format exists. If found throws an exception
	 */
	public synchronized void checkLegacyConfig() {
		try {
			legacyConfig = loadConfig(LegacyConfig.class);
		}
		catch (ConfigException e) {
			boolean isError = e.getConfigStatus().equals(ConfigStatus.READ);
			if (isError && Strings.CI.contains(e.getMessage(), "legacy")) {
				return;
			}
			else {
				throw e;
			}
		}
		if (legacyConfig != null) {
			throw new ConfigException(ConfigStatus.LEGACY, ConfigException.LEGACY_CONFIG);
		}
	}

	/**
	 * Returns current, if already set, or load stored configuration
	 * @return LegacyConfig object
	 * @throws ConfigException if config file didn't exist and configuration was created
	 * on spot
	 */
	public synchronized FullConfig current() throws ConfigException {
		if (currentConfig != null) {
			return currentConfig;
		}

		currentConfig = loadConfig(FullConfig.class);

		if (Objects.requireNonNull(currentConfig).isDefaults()) {
			throw new ConfigException(ConfigStatus.MISSING, ConfigException.NO_CONFIG_FILE_MSG);
		}

		// instantiate ServerProfileManager now we have config loaded and CLI arguments
		if (serverProfileManager == null) {
			serverProfileManager = new ServerProfileManager(currentConfig, cliArguments);
		}

		// run validations as this part is only reached first time
		serverProfileManager.validateProfileForExecution();

		return currentConfig;
	}

	/**
	 * Adds Jellyfin media library objects to configuration
	 * @param libraries List of libraries
	 */
	public void addServerLibraries(List<Library> libraries) {
		List<String> list = libraries.stream()
			.flatMap(library -> library.folders().stream())
			.map(Folder::path)
			.toList();
		currentConfig = currentConfig.toBuilder().libraryPaths(list).build();
	}

	public void checkMetadataConfiguration() {
		Map<JellyfinMetadata, String> metadata = current().getMetadata();

		List<String> missing = EnumSet.allOf(JellyfinMetadata.class)
			.stream()
			.filter(jfm -> !metadata.containsKey(jfm))
			.map(Enum::name)
			.toList();

		if (!missing.isEmpty()) {
			throw new ConfigException(ConfigStatus.ERROR,
					CONFIGURATION_INCOMPLETE.formatted(String.join(", ", missing)));
		}

		missing = EnumSet.allOf(JellyfinMetadata.class)
			.stream()
			.filter(jfm -> StringUtils.isBlank(metadata.get(jfm)))
			.map(Enum::name)
			.toList();

		if (!missing.isEmpty()) {
			throw new ConfigException(ConfigStatus.ERROR,
					CONFIGURATION_INCOMPLETE_VAL.formatted(String.join(", ", missing)));
		}
	}

	public boolean migrateConfig(String profileName) {
		try {
			FullConfig config = FullConfig.from(legacyConfig, profileName);

			// move current file as backup
			Path source = getConfigFile();
			Path target = source.resolveSibling(source.getFileName() + BAK);
			Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);

			// save current configuration
			configStorage.write(config);
		}
		catch (IOException e) {
			log.error("Failed to save new config file: {} > {}", e.getClass().getSimpleName(), e.getMessage());
			return false;
		}

		return true;
	}

	public String getRunningCommand() {
		return cliArguments == null ? "" : cliArguments.command();
	}

	public boolean profileExists(String name) {
		return current().getServers().containsKey(name);
	}

	public Set<String> getProfiles() {
		return current().getServers().keySet();
	}

	public void removeProfile(String profile) {
		current().getServers().remove(profile);
		configStorage.write(currentConfig);
	}

	/**
	 * Rename profile and also the default server if it's the same to be renamed
	 * @param source Source profile
	 * @param target target profile
	 */
	public void renameProfile(String source, String target) {
		JellyfinServerData jellyfinServerData = current().getServers().get(source);

		// "rename" (remove and put in the server map)
		current().getServers().remove(source);
		current().getServers().put(target, jellyfinServerData);

		// if defaultServer is the same, change it also
		if(current().getDefaultServer().equals(source)) {
			currentConfig = current().toBuilder().defaultServer(target).build();
		}
		configStorage.write(currentConfig);
	}

	/**
	 * Adds a new profile to the configuration
	 * @param name the profile name
	 * @param serverData server data
	 */
	public void addProfile(String name, JellyfinServerData serverData) {
		current().getServers().put(name, serverData);
		configStorage.write(currentConfig);
	}

	public JellyfinServerData getProfile(String name) {
		return current().getServers().get(name);
	}

	public void setDefaultProfile(String profile) {
		currentConfig = current().toBuilder().defaultServer(profile).build();
		configStorage.write(currentConfig);
	}

	@SuppressWarnings("unchecked")
	private <T> T loadConfig(Class<T> clazz) {
		T config;
		try {
			if (configStorage.exists()) {
				config = configStorage.read(clazz);
			}
			else if (clazz == FullConfig.class) {
				config = createDefaultConfig(clazz);
			}
			else {
				return null;
			}
		}
		catch (IOException _) {
			throw new ConfigException(ConfigStatus.READ, ConfigException.CONFIGURATION_READ_ERROR
				.formatted(clazz.equals(LegacyConfig.class) ? "legacy" : "current"));
		}

		return (T) switch (config) {
			case LegacyConfig _ -> config;
			case FullConfig fullConfig -> fullConfig.isDefaults() ? fullConfig : addCommandLineArgs(fullConfig);
			default -> throw new IllegalStateException("Unexpected value: " + config);
		};
	}

	private <T> T createDefaultConfig(Class<T> clazz) {
		JellyfinServerData serverData = new JellyfinServerData("http://localhost:8096", "");

		// @formatter:off
		Map<JellyfinMetadata, String> metadata = Map.of(
				JellyfinMetadata.TITLE,        "JF_TITLE",
				JellyfinMetadata.ARTIST,       "JF_ARTIST",
				JellyfinMetadata.ALBUM,        "JF_ALBUM",
				JellyfinMetadata.ALBUMARTIST, "JF_ALBUMARTIST");
		// @formatter:on

		@SuppressWarnings("unchecked")
		T config = (T) switch (clazz) {
			case Class<T> c when c == LegacyConfig.class -> LegacyConfig.createNewDefault(serverData, metadata);
			case Class<T> c when c == FullConfig.class || c == BasicConfig.class ->
				FullConfig.createNewDefault(serverData, metadata);

			default -> throw new IllegalStateException("Unexpected value: " + clazz);
		};

		configStorage.write(config);
		return config;
	}

	private FullConfig addCommandLineArgs(FullConfig config) {
		// Folders
		Set<Path> rootFolders = Objects.requireNonNullElse(cliArguments.folders(), List.<Path>of())
			.stream()
			.sorted()
			.collect(Collectors.toCollection(LinkedHashSet::new));

		// Remove children if recursive
		Set<Path> finalFolders = getFinalFolders(rootFolders);

		return config.toBuilder()
			.apply(cliArguments.apply())
			.recursive(cliArguments.recursive())
			.update(cliArguments.update())
			.rootFolders(finalFolders)
			.currentServer(cliArguments.serverProfile())
			.build();
	}

	private @NonNull Set<Path> getFinalFolders(Set<Path> rootFolders) {
		Set<Path> finalFolders;
		if (cliArguments.recursive()) {
			finalFolders = rootFolders.stream()
				.filter(path -> rootFolders.stream().noneMatch(other -> !path.equals(other) && path.startsWith(other)))
				.collect(Collectors.toCollection(LinkedHashSet::new));
		}
		else {
			finalFolders = new LinkedHashSet<>(rootFolders);
		}

		return finalFolders;
	}

}
