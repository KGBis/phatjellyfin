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

import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

@Singleton
public class DefaultServerCommandExecutor extends AbstractCommandExecutor {

	@Inject
	protected DefaultServerCommandExecutor(ConfigManager configManager, Console console, MessageManager messageManager,
			JellyfinClient jellyfinClient) {
		super(configManager, console, messageManager, jellyfinClient);
	}

	CommandStatus setDefaultProfile(String profile) {
		if (!configManager.profileExists(profile)) {
			return CommandStatus.NOT_FOUND;
		}

		configManager.setDefaultProfile(profile);
		return CommandStatus.EXECUTED;
	}

	@Override
	protected int executeCommand(CliArguments arguments) {
		String profile = arguments.name();
		CommandStatus commandStatus = setDefaultProfile(profile);
		int status = commandStatus.getStatus();

		switch (commandStatus) {
			case EXECUTED -> showSuccessSummary();
			case NOT_FOUND -> showNotFoundMessage(profile);
			default -> throw new IllegalStateException("Unexpected value: " + commandStatus);
		}
		return status;
	}

}
