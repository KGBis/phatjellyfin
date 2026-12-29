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
import io.github.kgbis.phatjellyfin.config.JellyfinServerData;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.net.URI;
import java.net.URL;

@Singleton
public class AddServerCommandExecutor extends AbstractCommandExecutor {

	@Inject
	public AddServerCommandExecutor(ConfigManager configManager, Console console, MessageManager messageManager,
			JellyfinClient jellyfinClient) {
		super(configManager, console, messageManager, jellyfinClient);
	}

	@Override
	protected int executeCommand(CliArguments arguments) {
		String name = arguments.name();
		String apiKey = arguments.apiKey();
		boolean replace = arguments.replace();
		String url = arguments.url();

		validateUrlAndApiKey(url, apiKey);
		CommandStatus commandStatus = addServer(name, url, apiKey, replace);
		int status = commandStatus.getStatus();

		switch (commandStatus) {
			case EXECUTED -> showSuccessSummary(name, replace);
			case ALREADY_EXISTS -> showNoReplaceWarning(name);
			default -> throw new IllegalStateException("Unexpected value: " + commandStatus);
		}

		return status;
	}

	/**
	 * particular showSuccessSummary method for AddServerCommandExecutor
	 * @param name Name of the server
	 * @param replace Whether the operation is add or replace
	 */
	protected void showSuccessSummary(String name, boolean replace) {
		JellyfinServerData jellyfinServerData = configManager.getProfile(name);
		console.println(messageManager.getCommandAddServerSummary(), (replace ? "updated" : "added"), name,
				jellyfinServerData.url(), jellyfinServerData.apiKeyStr());
	}

	/**
	 * Adds server data to profile
	 * @param name Profile name
	 * @param url Server URL
	 * @param apiKey Server API key
	 * @param replace should replace data
	 */
	private CommandStatus addServer(String name, String url, String apiKey, boolean replace) {
		// Profile name already registered
		if (configManager.profileExists(name) && !replace) {
			return CommandStatus.ALREADY_EXISTS;
		}

		JellyfinServerData serverData = JellyfinServerData.builder().url(url).apiKey(apiKey).build();
		configManager.addProfile(name, serverData);

		// return a success status
		return CommandStatus.EXECUTED;
	}

	/**
	 * Validates an URL for correctness. Abort execution (throws exception) if incorrect
	 * @param url String url to validate
	 * @param apiKey Server API key
	 */
	private void validateUrlAndApiKey(String url, String apiKey) {
		try {
			URL _ = URI.create(url).toURL();
		}
		catch (Exception e) {
			String msg = buildErrorMessage(e);
			abort(msg);
		}

		if (!Strings.CI.startsWithAny(url, "http://", "https://")) {
			abort(MessageManager.URL_NON_HTTP);
		}

		if (StringUtils.isNotBlank(apiKey) && !JellyfinServerData.isValidApiKey(apiKey)) {
			abort(MessageManager.API_KEY_INVALID);
		}
	}

	private String buildErrorMessage(Exception e) {
		String msg = e.getMessage();
		if (Strings.CI.startsWith(msg, "unknown protocol")) {
			msg = MessageManager.URL_UNKNOWN_PROTOCOL;
		}

		if (Strings.CI.startsWith(msg, "URI is not absolute")) {
			msg = MessageManager.URL_NON_ABSOLUTE;
		}
		return msg;
	}

	private void showNoReplaceWarning(String name) {
		console.println(messageManager.getCommandAddServerWarning(), name);
	}

}
