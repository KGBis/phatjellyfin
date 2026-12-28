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
import io.github.kgbis.phatjellyfin.Application;
import io.github.kgbis.phatjellyfin.action.CommandExecutor;
import io.github.kgbis.phatjellyfin.action.RootCommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import jakarta.inject.Inject;
import lombok.Getter;
import org.apache.commons.collections4.CollectionUtils;
import picocli.CommandLine;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

@Getter
@CommandLine.Command(name = Application.APP_NAME, header = "Update Jellyfin metadata with library's scanned data.",
		synopsisHeading = "%nUsage: ", description = "", mixinStandardHelpOptions = true,
		subcommands = { ListServersCommand.class, // config info
				AddServerCommand.class, // add server profile
				RemoveServerCommand.class, // remove server profile
				RenameServerCommand.class, // rename server profile
				DefaultServerCommand.class, // set default server profile
				CommandLine.HelpCommand.class // help
		})
public class RootCommand implements Callable<Integer> {

	private final CommandExecutor mainCommandExecutor;

	@CommandLine.Spec
	private CommandLine.Model.CommandSpec spec;

	@CommandLine.Option(names = { "-a", "--apply" }, description = "Apply changes to Jellyfin without asking.")
	private boolean apply = false;

	@CommandLine.Option(names = { "-r", "--recursive" }, description = "Scan folder(s) recursively.")
	private boolean recursive = false;

	@CommandLine.Option(names = { "-u", "--update-all" }, description = {
			"Update all files in the given paths in Jellyfin.",
			"Reads custom or standard TITLE, ALBUM, ALBUMARTIST and ARTIST tags, along with GENRE, TRACK, DISC_NO and YEAR." })
	private boolean update = false;

	@CommandLine.Option(names = { "-l", "--log-level" },
			description = "Logging levels: OFF, TRACE, DEBUG, INFO, WARN, ERROR (default: ${DEFAULT-VALUE})",
			converter = LogLevelConverter.class, scope = CommandLine.ScopeType.INHERIT)
	private Level logLevel = Level.INFO;

	@CommandLine.Option(names = { "-s", "--server" }, description = "Server profile to use. Omit to use default")
	private String serverProfile;

	// ariry = "0..*" allows executing subcommands without requiring <folders>
	@CommandLine.Parameters(index = "0..*", arity = "0..*", paramLabel = "<folders>",
			description = { "Source folders. Quote paths containing spaces and avoid final backslash.",
					"Examples: \"C:\\Music\\Some Artist\" or 'C:\\Music\\Some Artist'" })
	private List<Path> folders;

	@Inject
	public RootCommand(RootCommandExecutor mainActionExecutor) {
		this.mainCommandExecutor = mainActionExecutor;
	}

	@Override
	public Integer call() {
		// If no subcommand was invoked and no folders were passed, throw an usage error.
		if (CollectionUtils.isEmpty(folders)) {
			throw new CommandLine.ParameterException(spec.commandLine(), "Missing required parameter: '<folders>'");
		}

		// main PhatJellyfin action execution
		CliArguments arguments = CliArguments.builder()
			.apply(this.apply)
			.recursive(this.recursive)
			.update(this.update)
			.logLevel(this.logLevel)
			.serverProfile(this.serverProfile)
			.folders(List.copyOf(this.folders))
			.build();

		return getMainCommandExecutor().execute(arguments);
	}

}
