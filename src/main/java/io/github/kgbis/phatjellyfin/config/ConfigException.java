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

public class ConfigException extends RuntimeException {

	public static final String CONFIGURATION_INCOMPLETE = "Configuration is incomplete. Missing metadata key(s): %s";

	public static final String CONFIGURATION_INCOMPLETE_VAL = "Configuration is incomplete. Missing value(s) for metadata key(s): %s";

	public static final String NO_CONFIG_FILE_MSG = "No configuration file was found. A default configuration has been created.";

	public ConfigException(String message) {
		super(message);
	}

}
