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
package io.github.kgbis.phatjellyfin.action;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import io.github.kgbis.phatjellyfin.action.importer.Importer;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.action.importer.model.OperationResult;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.Library;
import io.github.kgbis.phatjellyfin.client.model.SystemInfo;
import io.github.kgbis.phatjellyfin.config.ConfigException;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.config.ConfigStatus;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;

import static io.github.kgbis.phatjellyfin.config.ConfigManager.BAK;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_SERVER_UNREACHABLE;

@Slf4j
@Singleton
public class RootCommandExecutor extends AbstractCommandExecutor {

	private final Importer importer;

	private final JellyfinClient jellyfinClient;

	private SystemInfo systemInfo;

	@Inject
	public RootCommandExecutor(ConfigManager configManager, Console console, Importer importer,
			JellyfinClient jellyfinClient, MessageManager messageManager) {
		super(configManager, console, messageManager);
		this.importer = importer;
		this.jellyfinClient = jellyfinClient;
	}

	@Override
	public int executeCommand(CliArguments arguments) {
		int status = 0;

		try {
			checkCompleteConfiguration();
			checkRootFolders();
			showConfig();
			checkJellyfinServer();
			importer.run();
		}
		catch (IOException | IllegalArgumentException e) {
			log.error(e.getMessage());
			abort(e.getMessage());
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			manageException(e);
		}
		catch (ConfigException e) {
			log.warn(e.getMessage());
			switch (e.getConfigStatus()) {
				case ConfigStatus.LEGACY -> manageLegacyConfig(e);
				case ConfigStatus.PROFILE_ERROR -> showMessageAndExit(e);
				default -> showConfigAndExit(e);
			}
			status = -1;
		}

		// execution finished
		return status;
	}

	private void checkCompleteConfiguration() {
		configManager.checkLegacyConfig();
		configManager.checkMetadataConfiguration();
	}

	/**
	 * Checks if folder path exists and we can read from it
	 */
	private void checkRootFolders() {
		OperationResult<Void> result = importer.rootFoldersExistAndReadable(configManager.current().getRootFolders());
		if (!result.isSuccess()) {
			abort(result.getErrorCause());
		}
	}

	private void showConfig() {
		console.print(messageManager.configMsg());
	}

	// SonarQube doesn't like re-interrupt "InterruptedException" in a foreign static
	// method
	@SuppressWarnings("java:S2142")
	private void checkJellyfinServer() {
		try {
			if (systemInfo == null) {
				systemInfo = jellyfinClient.getServerPublicInfo();
			}

			console.println(messageManager.serverInfoMsg(systemInfo.serverName(), systemInfo.version(),
					systemInfo.localAddress()));

			List<Library> libraries = jellyfinClient.getLibraries();
			configManager.addServerLibraries(libraries);
		}
		catch (IOException | InterruptedException e) {
			AbstractCommandExecutor.handleInterruptedException(e);
			abort(ERROR_SERVER_UNREACHABLE.formatted(e.getMessage()));
		}
	}

	private void manageLegacyConfig(ConfigException e) {
		String msg = messageManager.legacyConfig(e.getMessage());
		boolean update = console.confirm(msg);
		if (update) {
			String servername = "default";
			try {
				systemInfo = jellyfinClient.getServerPublicInfo();
				servername = systemInfo.serverName();
			}
			catch (IllegalArgumentException | IOException | InterruptedException exception) {
				log.warn("Trying to get server name. Error: {}", exception.getMessage());
				AbstractCommandExecutor.handleInterruptedException(e);
				if (exception instanceof InvalidFormatException) {
					Thread.currentThread().interrupt();
				}
			}
			String value = console.askWithDefault(MessageManager.MIGRATE_LEGACY_CONFIG.formatted(servername),
					servername);
			log.info(value);
			boolean success = configManager.migrateConfig(value);
			String file = configManager.getConfigFile().toString();
			String logFile = configManager.getLogFile().toString();
			console.println();
			console.println(success ? MessageManager.MIGRATION_COMPLETED.formatted(file, file + BAK)
					: MessageManager.MIGRATION_ERROR.formatted(logFile));
		}
		else {
			console.println();
			console.println(MessageManager.MIGRATION_SKIPPED);
		}

	}

	private void showMessageAndExit(ConfigException e) {
		console.println(e.getMessage());
	}

	private void showConfigAndExit(ConfigException e) {
		String file = configManager.getConfigFile().toString();
		String msg = messageManager.configError(e.getMessage(), file);
		console.println(msg);
	}

}
