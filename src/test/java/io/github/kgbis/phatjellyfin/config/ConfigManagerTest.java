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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.kgbis.phatjellyfin.config.Configuration.createDefaultConfig;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfigManagerTest {

	@Mock
	private ConfigStorage configStorage;

	@Mock
	private FullConfig currentConfig;

	@Mock
	private LegacyConfig legacyConfig;

	@Mock
	private CliArguments cliArguments;

	@InjectMocks
	private ConfigManager underTest;

	@BeforeEach
	void setUp() {
		underTest.storeArguments(cliArguments);
	}

	@Nested
	class BasicCurrentConfig {

		@Test
		void when_noConfigFileExists_then_throwsConfigException() {
			when(configStorage.exists()).thenReturn(false);

			// This is to show message and let user set their configuration file
			assertThrows(ConfigException.class, () -> underTest.current());
		}

		@Test
		void when_configFileExistsAndIsDefault_then_throwsConfigException() throws IOException {
			when(configStorage.exists()).thenReturn(true);
			when(configStorage.read(FullConfig.class)).thenReturn(FullConfig
				.createNewDefault(JellyfinServerData.builder().url("url").apiKey("apikey").build(), Map.of()));

			// This is to show message and let user set their configuration file
			assertThrows(ConfigException.class, () -> underTest.current());
		}

		@Test
		void when_configFileExistsAndIsNotDefault_then_returnsConfig() throws IOException {
			when(configStorage.exists()).thenReturn(true);
			when(configStorage.read(FullConfig.class)).thenReturn(createDefaultConfig());

			FullConfig config = assertDoesNotThrow(() -> underTest.current());
			assertNotNull(config);
			assertNotNull(config.getMetadata());
			assertNotNull(config.getServerData());
		}

	}

	@Nested
	class ProgramArgumentsConfig {

		@EnabledOnOs(OS.WINDOWS)
		@Test
		void when_repeatedFoldersInArguments_then_duplicatesAreRemoved_WindowsFilesystem() throws IOException {
			// @formatter:off
			List<Path> argsFolders = List.of(
					Path.of("c:/music/artist 1"),
					Path.of("c:/music/artist 2"),
					Path.of("C:/Music/ArtIst 1")
			);
			// @formatter:on

			when(configStorage.exists()).thenReturn(true);
			when(configStorage.read(FullConfig.class)).thenReturn(createDefaultConfig());
			when(cliArguments.folders()).thenReturn(argsFolders);

			FullConfig config = underTest.current();
			assertEquals(2, config.getRootFolders().size());
		}

		@Test
		void when_nonRecursiveScanAndChildFolders_then_allFoldersAreKept() throws IOException {
			// @formatter:off
			List<Path> argsFolders = List.of(
					Path.of("c:/music/artist 1"),
					Path.of("c:/music/artist 2"),
					Path.of("c:/music")
			);
			// @formatter:on

			when(configStorage.exists()).thenReturn(true);
			when(configStorage.read(FullConfig.class)).thenReturn(createDefaultConfig());
			when(cliArguments.recursive()).thenReturn(false);
			when(cliArguments.folders()).thenReturn(argsFolders);

			FullConfig config = underTest.current();
			assertEquals(3, config.getRootFolders().size());
		}

		@Test
		void when_recursiveScanAndChildFolders_then_onlyRootsAreKept() throws IOException {
			Path path1 = Path.of("c:/music");
			Path path2 = Path.of("x:/musical");

			// @formatter:off
			List<Path> argsFolders = List.of(
					Path.of("c:/music/artist 1"),
					Path.of("c:/music/artist 2"),
					path1,
					path2
			);
			// @formatter:on

			when(configStorage.exists()).thenReturn(true);
			when(configStorage.read(FullConfig.class)).thenReturn(createDefaultConfig());
			when(cliArguments.recursive()).thenReturn(true);
			when(cliArguments.folders()).thenReturn(argsFolders);

			FullConfig config = underTest.current();
			assertEquals(2, config.getRootFolders().size());
			assertEquals(Set.of(path1, path2), config.getRootFolders());
		}

	}

	@Nested
	class ConfigurationMigration {

		@Test
		void when_migrateConfigurationThrowsAnyException_then_returnsFalse()
				throws NoSuchFieldException, IllegalAccessException {
			Field field = ConfigManager.class.getDeclaredField("legacyConfig");
			field.setAccessible(true);
			field.set(underTest, Configuration.legacyConfig());

			when(configStorage.getConfigFile()).thenReturn(Path.of("/temp/file.json"));

			// Will throw a NoSuchFileException, hence returning false
			boolean migrated = underTest.migrateConfig("profile");

			assertFalse(migrated);
			verify(configStorage, never()).write(any());
		}

		@Test
		void when_migrateConfigurationFinishes_then_returnsTrue() throws NoSuchFieldException, IllegalAccessException {
			try (MockedStatic<Files> filesMock = mockStatic(Files.class)) {
				Field field = ConfigManager.class.getDeclaredField("legacyConfig");
				field.setAccessible(true);
				field.set(underTest, Configuration.legacyConfig());

				Path source = Path.of("/temp/file.json");
				Path target = Path.of("/temp/file.json.v1");
				when(configStorage.getConfigFile()).thenReturn(source);

				filesMock.when(() -> Files.move(source, target, StandardCopyOption.REPLACE_EXISTING))
					.thenReturn(target);
				boolean migrated = underTest.migrateConfig("profile");

				assertTrue(migrated);
				filesMock.verify(() -> Files.move(source, target, StandardCopyOption.REPLACE_EXISTING));
				verify(configStorage, times(1)).write(any(FullConfig.class));
			}

		}

	}

}