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
import com.beust.jcommander.Parameter;
import com.beust.jcommander.converters.PathConverter;
import lombok.Getter;

import java.nio.file.Path;
import java.util.List;

@Getter
public class CliArguments {

	static final String UPDATE_ALL = "--update-all";

	static final String UPDATE_USAGE = "Update all files in the given paths in Jellyfin. Reads custom or standard "
			+ "TITLE, ALBUM, ALBUMARTIST and ARTIST tags, along with GENRE, TRACK, DISC_NO and YEAR.";

	private static final String LEVELS = "Logging levels. OFF, TRACE, DEBUG, INFO, WARN, ERROR";

	@Parameter(names = { "-h", "--help" }, help = true, description = "Show this usage help")
	private boolean help;

	@Parameter(names = { "-a", "--apply" }, description = "Apply changes to Jellyfin without asking")
	private boolean apply = false;

	@Parameter(names = { "-r", "--recursive" }, description = "Scan folder(s) recursively")
	private boolean recursive = false;

	@Parameter(names = { "-u", UPDATE_ALL }, description = UPDATE_USAGE)
	private boolean update = false;

	@Parameter(names = { "-l", "--log-level" }, arity = 1, description = LEVELS, converter = LogLevelConverter.class,
			validateWith = LogLevelValidator.class)
	private Level logLevel = Level.INFO;

	@Parameter(required = true, description = "<folders>", converter = PathConverter.class,
			validateWith = PathValidator.class)
	private List<Path> folders;

}
