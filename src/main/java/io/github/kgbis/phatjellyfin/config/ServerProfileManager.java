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
import org.apache.commons.lang3.StringUtils;

import java.util.Set;

import static io.github.kgbis.phatjellyfin.config.ConfigException.NO_PROFILE_FOUND;
import static io.github.kgbis.phatjellyfin.config.ConfigException.NO_PROFILE_NO_DEFAULT;
import static io.github.kgbis.phatjellyfin.output.MessageManager.PROFILE_NOTFOUND_MESSAGE;

public class ServerProfileManager {

	private final CliArguments cliArguments;

	private final FullConfig config;

	public ServerProfileManager(FullConfig config, CliArguments cliArguments) {
		this.config = config;
		this.cliArguments = cliArguments;
	}

	/**
	 * Validates the asked profile to run exists. Null profile means
	 * {@code --server profile} was not used
	 */
	public void validateProfileForExecution() {
		String serverProfile = cliArguments.serverProfile();

		// If no server profile or default server, then error
		if (serverProfile == null && StringUtils.isBlank(config.getDefaultServer())) {
			throw new ConfigException(ConfigStatus.ERROR, NO_PROFILE_NO_DEFAULT);
		}

		// if no '--server' argument was used just return, it's ok, default will be used
		if (serverProfile == null) {
			return;
		}

		Set<String> profiles = config.getServers().keySet();
		if (!profiles.contains(serverProfile)) {
			String msg = NO_PROFILE_FOUND.formatted(serverProfile);
			String defaultServer = StringUtils.isBlank(config.getDefaultServer()) ? "<none>"
					: config.getDefaultServer();
			throw new ConfigException(ConfigStatus.PROFILE_ERROR,
					PROFILE_NOTFOUND_MESSAGE.formatted(msg, defaultServer, String.join(", ", profiles)));
		}
	}

}
