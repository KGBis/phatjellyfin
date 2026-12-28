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
package io.github.kgbis.phatjellyfin.arguments;

import ch.qos.logback.classic.Level;
import org.apache.commons.lang3.StringUtils;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.TypeConversionException;

import java.util.Set;

public class LogLevelConverter implements ITypeConverter<Level> {

	private static final Set<String> VALID_LEVELS = Set.of("OFF", "TRACE", "DEBUG", "INFO", "WARN", "ERROR");

	@Override
	public Level convert(String value) {
		if (!VALID_LEVELS.contains(StringUtils.upperCase(value))) {
			throw new TypeConversionException(
					"Invalid value '%s'. Level must be one of: %s".formatted(value, VALID_LEVELS));
		}
		// Como ya validamos contra el Set, sabemos que toLevel devolverá el nivel exacto
		return Level.toLevel(value.toUpperCase());
	}

}
