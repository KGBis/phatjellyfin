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
public class RenameServerCommandExecutor extends AbstractCommandExecutor {

	@Inject
	public RenameServerCommandExecutor(ConfigManager configManager, Console console, MessageManager messageManager,
			JellyfinClient jellyfinClient) {
		super(configManager, console, messageManager, jellyfinClient);
	}

	CommandStatus rename(String source, String target, boolean apply) {
		boolean profileExists = checkIfProfileExists(source);
		if (!profileExists) {
			return CommandStatus.NOT_FOUND;
		}

		boolean targetProfileExists = checkIfProfileExists(target);
		if (targetProfileExists) {
			return CommandStatus.ALREADY_EXISTS;
		}

		boolean confirm = confirm(apply, MessageManager.PROFILE_RENAME, source, target);
		if (!confirm) {
			return CommandStatus.CANCELLED;
		}

		configManager.renameProfile(source, target);
		return CommandStatus.EXECUTED;
	}

	@Override
	protected int executeCommand(CliArguments arguments) {
		String profile = arguments.name();
		String targetProfile = arguments.newName();
		boolean apply = arguments.apply();

		CommandStatus cmdStatus = rename(profile, targetProfile, apply);
		int status = cmdStatus.getStatus();
		switch (cmdStatus) {
			case EXECUTED -> showSuccessSummary();
			case CANCELLED -> showCommandCancelled();
			case NOT_FOUND -> showNotFoundMessage(profile);
			case ALREADY_EXISTS -> showAlreadyExistsMessage(targetProfile);
			default -> throw new IllegalStateException("Unexpected value: " + cmdStatus);
		}

		return status;
	}

}
