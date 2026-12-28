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
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_INVALIDFORMAT_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_READ_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_UNKNOWNPROPERTY_CONFIG;

@Slf4j
public abstract class AbstractCommandExecutor implements CommandExecutor {

	protected final ConfigManager configManager;

	protected final Console console;

	protected final MessageManager messageManager;

	protected AbstractCommandExecutor(ConfigManager configManager, Console console, MessageManager messageManager) {
		this.configManager = configManager;
		this.console = console;
		this.messageManager = messageManager;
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

		// Check if a command is provided
		if (StringUtils.isNotBlank(arguments.command())) {
			console.println(MessageManager.COMMAND_RUNNING, arguments.command());
		}

		return executeCommand(arguments);
	}

	public static void handleInterruptedException(Exception e) {
		if (e instanceof InterruptedException) {
			Thread.currentThread().interrupt();
		}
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

}
