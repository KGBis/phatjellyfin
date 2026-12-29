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

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import io.github.kgbis.phatjellyfin.Application;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.SystemInfo;
import io.github.kgbis.phatjellyfin.config.ConfigException;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.config.ConfigManager.BAK;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_INVALIDFORMAT_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_READ_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_UNKNOWNPROPERTY_CONFIG;

@Slf4j
public abstract class AbstractCommandExecutor implements CommandExecutor {

	protected final ConfigManager configManager;

	protected final Console console;

	protected final MessageManager messageManager;

	protected final JellyfinClient jellyfinClient;

	protected AbstractCommandExecutor(ConfigManager configManager, Console console, MessageManager messageManager,
			JellyfinClient jellyfinClient) {
		this.configManager = configManager;
		this.console = console;
		this.messageManager = messageManager;
		this.jellyfinClient = jellyfinClient;
	}

	public static void handleInterruptedException(Exception e) {
		if (e instanceof InterruptedException) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Entry point
	 * @param arguments Arguments from Command
	 * @return execution code
	 */
	@Override
	public int execute(CliArguments arguments) {
		// Store arguments and print logo
		configManager.storeArguments(arguments);
		console.println(messageManager.logo());

		// Check if old format configuration and migrate if needed
		if (configManager.checkLegacyConfig()) {
			return manageLegacyConfig().getStatus();
		}

		// Check if a command is provided
		if (StringUtils.isNotBlank(arguments.command())) {
			console.println(MessageManager.COMMAND_RUNNING, arguments.command());
		}

		return executeCommand(arguments);
	}

	protected abstract int executeCommand(CliArguments arguments);

	protected boolean checkIfProfileExists(String name) {
		return configManager.profileExists(name);
	}

	protected boolean confirm(boolean apply, String message, Object... messageArgs) {
		if (!apply) {
			console.println();
		}
		boolean result = apply || console.confirm(message.formatted(messageArgs));
		if (!apply) {
			console.println();
		}
		return result;
	}

	protected void showSuccessSummary() {
		console.println(MessageManager.COMMAND_FINISHED);
		console.println();
	}

	protected void showAlreadyExistsMessage(String profile) {
		console.println(MessageManager.PROFILE_ALREADY_EXISTS, profile);
	}

	protected void showNotFoundMessage(String profile) {
		Set<String> profiles = configManager.getProfiles();
		console.println(MessageManager.PROFILE_NAME_NOTFOUND, profile, String.join(", ", profiles));
	}

	protected void showCommandCancelled() {
		console.println(MessageManager.COMMAND_CANCELLED, configManager.getRunningCommand());
	}

	protected void manageException(Exception e) {
		log.error(e.getMessage());
		String msg = getErrorMsg(e, configManager.getConfigFile().toString());
		abort(msg);
	}

	/**
	 * Utility method to show error message to console and exit
	 * @param message Message to show
	 */
	protected void abort(String message) {
		throw new Application.ApplicationException(message);
	}

	private @NonNull String getErrorMsg(Exception e, String file) {
		return switch (e) {
			case InvalidFormatException ife -> {
				Object value = ife.getValue();
				List<JsonMappingException.Reference> path = ife.getPath();
				String fieldName = path.isEmpty() ? "" : path.getLast().getFieldName();
				Class<?> targetType = ife.getTargetType();
				String target = "";
				if (targetType.isAssignableFrom(JellyfinMetadata.class)) {
					target = Arrays.stream(JellyfinMetadata.values()).map(Enum::name).collect(Collectors.joining(", "));
				}
				yield ERROR_INVALIDFORMAT_CONFIG.formatted(file, fieldName, value, target);
			}
			case UnrecognizedPropertyException upe -> {
				String propertyName = upe.getPropertyName();
				String known = upe.getKnownPropertyIds()
					.stream()
					.map(Object::toString)
					.collect(Collectors.joining(", "));
				yield ERROR_UNKNOWNPROPERTY_CONFIG.formatted(file, propertyName, known);
			}
			default -> ERROR_READ_CONFIG.formatted(file);
		};
	}

	@SuppressWarnings("java:S2142")
	private CommandStatus manageLegacyConfig() {
		String msg = messageManager.legacyConfig(ConfigException.LEGACY_CONFIG);
		boolean update = console.confirm(msg);
		if (update) {
			String servername = "default";
			try {
				SystemInfo systemInfo = jellyfinClient.getServerPublicInfo();
				servername = systemInfo.serverName();
			}
			catch (IllegalArgumentException | IOException | InterruptedException exception) {
				log.warn("Trying to get server name. Error: {}", exception.getMessage());
				AbstractCommandExecutor.handleInterruptedException(exception);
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
			return success ? CommandStatus.EXECUTED : CommandStatus.ERROR;
		}
		else {
			console.println();
			console.println(MessageManager.MIGRATION_SKIPPED);
			return CommandStatus.CANCELLED;
		}
	}

}
